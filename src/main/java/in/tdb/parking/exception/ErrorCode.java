package in.tdb.parking.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {
    VALIDATION_FAILED(HttpStatus.BAD_REQUEST),
    NOT_FOUND(HttpStatus.NOT_FOUND),
    GROUND_NOT_FOUND(HttpStatus.NOT_FOUND),
    GROUND_CODE_EXISTS(HttpStatus.CONFLICT),
    GROUND_INACTIVE(HttpStatus.CONFLICT),
    WINDOW_NOT_FOUND(HttpStatus.NOT_FOUND),
    WINDOW_OVERLAP(HttpStatus.CONFLICT),
    CAPACITY_EXCEEDS_GROUND(HttpStatus.BAD_REQUEST),
    INSUFFICIENT_SPACES(HttpStatus.CONFLICT),
    WINDOW_STARTED(HttpStatus.CONFLICT),
    BOOKING_NOT_FOUND(HttpStatus.NOT_FOUND),
    ACTIVE_BOOKING_EXISTS(HttpStatus.CONFLICT),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED),
    NOT_ACCEPTABLE(HttpStatus.NOT_ACCEPTABLE),
    UNSUPPORTED_MEDIA_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE),
    TATKAL_NOT_OPEN(HttpStatus.CONFLICT),
    TATKAL_FULL(HttpStatus.CONFLICT),
    IDEMPOTENCY_KEY_REQUIRED(HttpStatus.BAD_REQUEST),
    IDEMPOTENCY_KEY_REUSED(HttpStatus.UNPROCESSABLE_ENTITY),
    PASS_CANCELLED(HttpStatus.CONFLICT),
    PASS_NOT_AVAILABLE(HttpStatus.CONFLICT),
    SERVICE_BUSY(HttpStatus.SERVICE_UNAVAILABLE),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR);

    private final HttpStatus status;
}
