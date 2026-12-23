package in.tdb.parking.window;

import in.tdb.parking.common.error.BusinessException;
import in.tdb.parking.common.error.ErrorCode;
import in.tdb.parking.ground.GroundService;
import in.tdb.parking.ground.ParkingGround;
import in.tdb.parking.window.dto.CreateWindowRequest;
import in.tdb.parking.window.dto.WindowResponse;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class WindowService {

    static final int MAX_DAYS_AHEAD = 90;

    private final WindowRepository windows;
    private final GroundService grounds;
    private final Clock clock;

    @Transactional
    public WindowResponse create(String groundCode, CreateWindowRequest request) {
        // The lock stops two overlapping windows being created at the same moment.
        ParkingGround ground = grounds.lock(groundCode);
        if (!ground.isActive()) {
            throw new BusinessException(ErrorCode.GROUND_INACTIVE, "Parking ground is inactive");
        }
        LocalTime start = request.startTime();
        LocalTime end =
                request.endTime() != null
                        ? request.endTime()
                        : start.plusMinutes(ground.getDefaultWindowMinutes());
        validateTimes(request.date(), start, end);
        if (request.capacity() > ground.getTotalSpaces()) {
            throw new BusinessException(
                    ErrorCode.CAPACITY_EXCEEDS_GROUND,
                    "Capacity is larger than the ground",
                    Map.of("totalSpaces", ground.getTotalSpaces()));
        }
        if (windows.overlaps(ground.getId(), request.date(), start, end)) {
            throw new BusinessException(
                    ErrorCode.WINDOW_OVERLAP, "Another window on this ground overlaps this time");
        }
        ParkingWindow window =
                new ParkingWindow(ground, request.date(), start, end, request.capacity());
        return WindowResponse.from(windows.save(window));
    }

    @Transactional(readOnly = true)
    public WindowResponse get(UUID id) {
        return WindowResponse.from(require(id));
    }

    @Transactional(readOnly = true)
    public ParkingWindow require(UUID id) {
        return windows.findById(id)
                .orElseThrow(
                        () ->
                                new BusinessException(
                                        ErrorCode.WINDOW_NOT_FOUND, "Parking window not found"));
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

    private static BusinessException invalid(String field, String problem) {
        return new BusinessException(
                ErrorCode.VALIDATION_FAILED, "Request validation failed", Map.of(field, problem));
    }
}
