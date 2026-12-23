package in.tdb.parking.booking.controller;

import in.tdb.parking.booking.contract.BookingRequest;
import in.tdb.parking.booking.contract.BookingResponse;
import in.tdb.parking.booking.service.BookingService;
import in.tdb.parking.common.Response;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class BookingController {

    private final BookingService service;

    @PostMapping("/api/windows/{windowId}/bookings")
    public ResponseEntity<Response<BookingResponse>> book(
            @PathVariable UUID windowId, @Valid @RequestBody BookingRequest request) {
        BookingResponse booking = service.book(windowId, request);
        return ResponseEntity.created(URI.create("/api/bookings/" + booking.id()))
                .body(Response.of(booking, "Booking confirmed"));
    }

    @GetMapping("/api/bookings/{id}")
    public Response<BookingResponse> get(@PathVariable UUID id) {
        return Response.of(service.get(id), "Booking");
    }
}
