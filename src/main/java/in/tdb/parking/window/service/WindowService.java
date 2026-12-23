package in.tdb.parking.window.service;

import in.tdb.parking.booking.model.BookingType;
import in.tdb.parking.exception.ApiException;
import in.tdb.parking.exception.ErrorCode;
import in.tdb.parking.ground.model.ParkingGround;
import in.tdb.parking.ground.service.GroundService;
import in.tdb.parking.tatkal.service.TatkalPolicy;
import in.tdb.parking.window.contract.AvailabilityResponse;
import in.tdb.parking.window.contract.CreateWindowRequest;
import in.tdb.parking.window.contract.WindowResponse;
import in.tdb.parking.window.model.ParkingWindow;
import in.tdb.parking.window.repository.WindowRepository;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class WindowService {

    static final int MAX_DAYS_AHEAD = 90;

    private final WindowRepository windows;
    private final GroundService grounds;
    private final Clock clock;
    private final ModelMapper mapper;
    private final TatkalPolicy tatkal;
    private final EntityManager entityManager;

    @Transactional
    public WindowResponse create(String groundCode, CreateWindowRequest request) {
        // The lock stops two overlapping windows being created at the same moment.
        ParkingGround ground = grounds.lock(groundCode);
        if (!ground.isActive()) {
            throw new ApiException(ErrorCode.GROUND_INACTIVE, "Parking ground is inactive");
        }
        LocalTime start = request.getStartTime();
        LocalTime end =
                request.getEndTime() != null
                        ? request.getEndTime()
                        : start.plusMinutes(ground.getDefaultWindowMinutes());
        validateTimes(request.getDate(), start, end);
        if (request.getCapacity() > ground.getTotalSpaces()) {
            throw new ApiException(
                    ErrorCode.CAPACITY_EXCEEDS_GROUND,
                    "Capacity is larger than the ground",
                    Map.of("totalSpaces", ground.getTotalSpaces()));
        }
        if (windows.overlaps(ground.getId(), request.getDate(), start, end)) {
            throw new ApiException(
                    ErrorCode.WINDOW_OVERLAP, "Another window on this ground overlaps this time");
        }
        ParkingWindow window =
                new ParkingWindow(
                        ground,
                        request.getDate(),
                        start,
                        end,
                        request.getCapacity(),
                        Boolean.TRUE.equals(request.getTatkalEnabled()));
        windows.save(window);
        return respond(window);
    }

    @Transactional(readOnly = true)
    public WindowResponse get(UUID id) {
        return respond(require(id));
    }

    @Transactional(readOnly = true)
    public ParkingWindow require(UUID id) {
        return windows.findById(id)
                .orElseThrow(
                        () ->
                                new ApiException(
                                        ErrorCode.WINDOW_NOT_FOUND, "Parking window not found"));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void reserve(ParkingWindow window, int spaces) {
        UUID id = window.getId();
        boolean sold =
                tatkal.holdsBackPool(window)
                        ? windows.reserveOutsidePool(id, spaces) == 1
                        : windows.reserveAnyUnsold(id, spaces) == 1;
        if (!sold) {
            int remaining = tatkal.generalRemaining(reload(window));
            throw new ApiException(
                    ErrorCode.INSUFFICIENT_SPACES,
                    "Requested %d spaces but only %d remain in this window"
                            .formatted(spaces, remaining),
                    Map.of("requested", spaces, "remaining", remaining));
        }
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void reserveTatkal(ParkingWindow window) {
        if (!tatkal.isOpen(window)) {
            throw new ApiException(
                    ErrorCode.TATKAL_NOT_OPEN, "Tatkal booking is not open for this window");
        }
        if (windows.reserveTatkal(window.getId()) == 0) {
            throw new ApiException(ErrorCode.TATKAL_FULL, "No tatkal spaces are left");
        }
    }

    /** A general booking cancelled late feeds the tatkal pool instead of general sale. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void release(ParkingWindow window, BookingType type, int spaces) {
        if (type == BookingType.TATKAL) {
            windows.releaseTatkal(window.getId());
        } else if (tatkal.sendsCancellationsToPool(window)) {
            windows.releaseToPool(window.getId(), spaces);
        } else {
            windows.release(window.getId(), spaces);
        }
    }

    @Transactional(readOnly = true)
    public AvailabilityResponse availability(UUID id) {
        ParkingWindow window = require(id);
        return new AvailabilityResponse(
                tatkal.generalRemaining(window),
                window.isTatkalEnabled() ? tatkal.tatkalRemaining(window) : 0,
                window.isTatkalEnabled() ? tatkal.opensAt(window) : null,
                tatkal.isOpen(window));
    }

    /** The counters change by bulk update, so an already loaded window is out of date. */
    private ParkingWindow reload(ParkingWindow window) {
        entityManager.refresh(window);
        return window;
    }

    private WindowResponse respond(ParkingWindow window) {
        WindowResponse response = mapper.map(window, WindowResponse.class);
        response.setGroundCode(window.getGround().getCode());
        response.setDate(window.getWindowDate());
        response.setSold(window.getSold() + window.getTatkalSold());
        response.setRemaining(tatkal.generalRemaining(window));
        return response;
    }

    private void validateTimes(LocalDate date, LocalTime start, LocalTime end) {
        if (!isWholeMinute(start) || !isWholeMinute(end)) {
            throw invalid("startTime", "times must be in whole minutes");
        }
        if (!end.isAfter(start)) {
            throw invalid("endTime", "must be after the start time, on the same day");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        if (!date.atTime(start).isAfter(now)) {
            throw invalid("date", "window must start in the future");
        }
        if (date.isAfter(now.toLocalDate().plusDays(MAX_DAYS_AHEAD))) {
            throw invalid("date", "must be within " + MAX_DAYS_AHEAD + " days");
        }
    }

    private static boolean isWholeMinute(LocalTime time) {
        return time.equals(time.truncatedTo(ChronoUnit.MINUTES));
    }

    private static ApiException invalid(String field, String problem) {
        return new ApiException(
                ErrorCode.VALIDATION_FAILED, "Request validation failed", Map.of(field, problem));
    }
}
