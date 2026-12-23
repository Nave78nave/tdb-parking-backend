package in.tdb.parking.tatkal.controller;

import in.tdb.parking.booking.contract.BookingRequest;
import in.tdb.parking.booking.controller.StoredResponses;
import in.tdb.parking.booking.model.BookingType;
import in.tdb.parking.booking.service.IdempotentBookingService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class TatkalController {

    private final IdempotentBookingService bookings;

    @PostMapping("/api/windows/{windowId}/tatkal-bookings")
    public ResponseEntity<String> book(
            @PathVariable UUID windowId,
            @RequestHeader(name = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody BookingRequest request,
            HttpServletRequest http) {
        return StoredResponses.toEntity(
                bookings.book(
                        idempotencyKey,
                        BookingType.TATKAL,
                        windowId,
                        request,
                        http.getRequestURI()));
    }
}
