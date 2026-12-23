package in.tdb.parking.idempotency.model;

import java.util.UUID;

/** A response as first sent. {@code bookingId} is null when the request was rejected. */
public record StoredResponse(int status, String body, UUID bookingId) {}
