package in.tdb.parking.booking.controller;

import in.tdb.parking.booking.contract.BookingRequest;
import in.tdb.parking.booking.contract.BookingResponse;
import in.tdb.parking.booking.service.BookingService;
import in.tdb.parking.booking.service.IdempotentBookingService;
import in.tdb.parking.common.Response;
import in.tdb.parking.idempotency.model.StoredResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class BookingController {

    private final BookingService service;
    private final IdempotentBookingService idempotentBookings;

    /** The body is sent as stored, so a resend receives exactly what the first request did. */
    @PostMapping("/api/windows/{windowId}/bookings")
    public ResponseEntity<String> book(
            @PathVariable UUID windowId,
            @RequestHeader(name = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody BookingRequest request,
            HttpServletRequest http) {
        StoredResponse stored =
                idempotentBookings.book(idempotencyKey, windowId, request, http.getRequestURI());
        ResponseEntity.BodyBuilder response =
                ResponseEntity.status(stored.status()).contentType(MediaType.APPLICATION_JSON);
        if (stored.bookingId() != null) {
            response.location(URI.create("/api/bookings/" + stored.bookingId()));
        }
        return response.body(stored.body());
    }

    @PostMapping("/api/bookings/{id}/cancel")
    public Response<BookingResponse> cancel(@PathVariable UUID id) {
        return Response.of(service.cancel(id), "Booking cancelled");
    }

    @GetMapping("/api/bookings/{id}")
    public Response<BookingResponse> get(@PathVariable UUID id) {
        return Response.of(service.get(id), "Booking");
    }
}
