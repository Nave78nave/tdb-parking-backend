package in.tdb.parking.booking.service;

import in.tdb.parking.booking.contract.BookingRequest;
import in.tdb.parking.booking.contract.BookingResponse;
import in.tdb.parking.booking.model.Booking;
import in.tdb.parking.booking.model.BookingType;
import in.tdb.parking.booking.repository.BookingRepository;
import in.tdb.parking.common.util.PhoneNormalizer;
import in.tdb.parking.common.util.VehicleRegNormalizer;
import in.tdb.parking.exception.ApiException;
import in.tdb.parking.exception.ErrorCode;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingRepository bookings;
    private final WindowService windows;
    private final ActiveHoldService holds;
    private final Clock clock;

    @Transactional
    public BookingResponse book(UUID windowId, BookingRequest request) {
        ParkingWindow window = windows.require(windowId);
        if (!window.getGround().isActive()) {
            throw new ApiException(ErrorCode.GROUND_INACTIVE, "Parking ground is inactive");
        }
        if (window.hasStarted(LocalDateTime.now(clock))) {
            throw new ApiException(
                    ErrorCode.WINDOW_STARTED, "This parking window has already started");
        }
        String phone =
                PhoneNormalizer.normalize(request.phone())
                        .orElseThrow(() -> invalid("phone", "not an Indian mobile number"));
        List<String> vehicles = normalizeVehicles(request.vehicles());

        Booking booking =
                new Booking(
                        window,
                        request.pilgrimName().strip(),
                        phone,
                        vehicles,
                        BookingType.GENERAL,
                        clock.instant().truncatedTo(ChronoUnit.MICROS));
        bookings.save(booking);
        holds.claim(booking);
        windows.reserve(windowId, vehicles.size());
        return BookingResponse.from(booking);
    }

    @Transactional(readOnly = true)
    public BookingResponse get(UUID id) {
        return bookings.findById(id)
                .map(BookingResponse::from)
                .orElseThrow(
                        () -> new ApiException(ErrorCode.BOOKING_NOT_FOUND, "Booking not found"));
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
