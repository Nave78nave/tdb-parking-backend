package in.tdb.parking.booking.service;

import in.tdb.parking.booking.contract.BookingRequest;
import in.tdb.parking.booking.contract.BookingResponse;
import in.tdb.parking.booking.model.Booking;
import in.tdb.parking.booking.model.BookingStatus;
import in.tdb.parking.booking.model.BookingType;
import in.tdb.parking.booking.repository.BookingRepository;
import in.tdb.parking.common.util.PhoneNormalizer;
import in.tdb.parking.common.util.VehicleRegNormalizer;
import in.tdb.parking.exception.ApiException;
import in.tdb.parking.exception.ErrorCode;
import in.tdb.parking.receipt.service.ReceiptService;
import in.tdb.parking.window.model.ParkingWindow;
import in.tdb.parking.window.service.WindowService;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingRepository bookings;
    private final WindowService windows;
    private final ActiveHoldService holds;
    private final ReceiptService receipts;
    private final Clock clock;
    private final ModelMapper mapper;

    @Transactional
    public BookingResponse book(BookingType type, UUID windowId, BookingRequest request) {
        ParkingWindow window = windows.require(windowId);
        if (!window.getGround().isActive()) {
            throw new ApiException(ErrorCode.GROUND_INACTIVE, "Parking ground is inactive");
        }
        if (window.hasStarted(LocalDateTime.now(clock))) {
            throw new ApiException(
                    ErrorCode.WINDOW_STARTED, "This parking window has already started");
        }
        String phone =
                PhoneNormalizer.normalize(request.getPhone())
                        .orElseThrow(() -> invalid("phone", "not an Indian mobile number"));
        List<String> vehicles = normalizeVehicles(request.getVehicles());
        if (type == BookingType.TATKAL && vehicles.size() != 1) {
            throw invalid("vehicles", "tatkal allows exactly one vehicle");
        }

        Booking booking =
                new Booking(
                        window,
                        request.getPilgrimName().strip(),
                        phone,
                        vehicles,
                        type,
                        clock.instant().truncatedTo(ChronoUnit.MICROS));
        bookings.save(booking);
        holds.claim(booking);
        if (type == BookingType.TATKAL) {
            windows.reserveTatkal(window);
        } else {
            windows.reserve(window, vehicles.size());
        }
        // Last, so that every path locks the window row first and the counter row second.
        booking.assignReceipt(receipts.next(window.getGround().getCode(), booking.getCreatedAt()));
        return toResponse(booking);
    }

    /**
     * Cancelling an already cancelled booking changes nothing and returns it, so that a resent
     * request succeeds.
     */
    @Transactional
    public BookingResponse cancel(UUID id) {
        Booking booking = require(id);
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            return toResponse(booking);
        }
        ParkingWindow window = booking.getWindow();
        LocalDateTime now = LocalDateTime.now(clock);
        if (window.hasStarted(now)) {
            throw new ApiException(
                    ErrorCode.WINDOW_STARTED,
                    "A booking cannot be cancelled once its window has started");
        }
        BookingType type = booking.getBookingType();
        int spaces = booking.getSpaces();
        int changed =
                bookings.cancel(
                        id,
                        clock.instant().truncatedTo(ChronoUnit.MICROS),
                        BookingStatus.CONFIRMED,
                        BookingStatus.CANCELLED);
        if (changed == 1) {
            holds.release(id);
            if (type == BookingType.TATKAL) {
                windows.releaseTatkal(window);
            } else {
                windows.release(window, spaces);
            }
        }
        return toResponse(require(id));
    }

    @Transactional(readOnly = true)
    public BookingResponse get(UUID id) {
        return toResponse(require(id));
    }

    private Booking require(UUID id) {
        return bookings.findById(id)
                .orElseThrow(
                        () -> new ApiException(ErrorCode.BOOKING_NOT_FOUND, "Booking not found"));
    }

    /** Fields named differently from the entity, or derived from it, are set by hand. */
    private BookingResponse toResponse(Booking booking) {
        ParkingWindow window = booking.getWindow();
        BookingResponse response = mapper.map(booking, BookingResponse.class);
        response.setWindowId(window.getId());
        response.setGroundCode(window.getGround().getCode());
        response.setDate(window.getWindowDate());
        response.setStartTime(window.getStartTime());
        response.setEndTime(window.getEndTime());
        // Copied while the transaction is open, because the list loads lazily.
        response.setVehicles(List.copyOf(booking.getVehicles()));
        response.setRefundable(booking.getBookingType() != BookingType.TATKAL);
        return response;
    }

    private static List<String> normalizeVehicles(List<String> raw) {
        List<String> vehicles = new ArrayList<>();
        Map<String, Object> problems = new LinkedHashMap<>();
        for (int i = 0; i < raw.size(); i++) {
            String field = "vehicles[" + i + "]";
            String vehicle = VehicleRegNormalizer.normalize(raw.get(i)).orElse(null);
            if (vehicle == null) {
                problems.put(field, "not a valid registration number");
            } else if (vehicles.contains(vehicle)) {
                problems.put(field, "listed more than once");
            } else {
                vehicles.add(vehicle);
            }
        }
        if (!problems.isEmpty()) {
            throw new ApiException(
                    ErrorCode.VALIDATION_FAILED, "Request validation failed", problems);
        }
        return vehicles;
    }

    private static ApiException invalid(String field, String problem) {
        return new ApiException(
                ErrorCode.VALIDATION_FAILED, "Request validation failed", Map.of(field, problem));
    }
}
