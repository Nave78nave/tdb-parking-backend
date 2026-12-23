package in.tdb.parking.booking.controller;

import in.tdb.parking.idempotency.model.StoredResponse;
import java.net.URI;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

/** The body is sent as stored, so a resend receives exactly what the first request did. */
public final class StoredResponses {

    private StoredResponses() {}

    public static ResponseEntity<String> toEntity(StoredResponse stored) {
        ResponseEntity.BodyBuilder response =
                ResponseEntity.status(stored.status()).contentType(MediaType.APPLICATION_JSON);
        if (stored.bookingId() != null) {
            response.location(URI.create("/api/bookings/" + stored.bookingId()));
        }
        return response.body(stored.body());
    }
}
