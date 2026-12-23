package in.tdb.parking.booking.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import in.tdb.parking.booking.contract.BookingRequest;
import in.tdb.parking.booking.contract.BookingResponse;
import in.tdb.parking.booking.model.BookingType;
import in.tdb.parking.common.Response;
import in.tdb.parking.exception.ApiErrorFactory;
import in.tdb.parking.idempotency.model.StoredResponse;
import in.tdb.parking.idempotency.service.IdempotencyService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** Books once per Idempotency-Key and keeps exactly what was answered. */
@Service
@RequiredArgsConstructor
public class IdempotentBookingService {

    private final BookingService bookings;
    private final IdempotencyService idempotency;
    private final ApiErrorFactory errors;
    private final ObjectMapper json;

    public StoredResponse book(
            String key, BookingType type, UUID windowId, BookingRequest request, String path) {
        return idempotency.execute(
                key,
                // General requests are fingerprinted as before tatkal, so stored keys still match.
                type == BookingType.GENERAL
                        ? List.of(windowId, request)
                        : List.of(type, windowId, request),
                () -> {
                    BookingResponse booking = bookings.book(type, windowId, request);
                    return new StoredResponse(
                            HttpStatus.CREATED.value(),
                            write(Response.of(booking, "Booking confirmed")),
                            booking.getId());
                },
                rejected ->
                        new StoredResponse(
                                rejected.getCode().getStatus().value(),
                                write(
                                        errors.create(
                                                rejected.getCode(),
                                                rejected.getMessage(),
                                                rejected.getDetails(),
                                                path)),
                                null));
    }

    private String write(Object body) {
        try {
            return json.writeValueAsString(body);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Could not serialise the response", ex);
        }
    }
}
