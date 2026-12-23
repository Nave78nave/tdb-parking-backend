package in.tdb.parking.exception;

import in.tdb.parking.common.RequestIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class CustomGlobalExceptionHandler {

    private final Clock clock;

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiError> handleBusiness(ApiException ex, HttpServletRequest req) {
        return build(ex.getCode(), ex.getMessage(), ex.getDetails(), req);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleInvalidBody(
            MethodArgumentNotValidException ex, HttpServletRequest req) {
        Map<String, Object> fields = new LinkedHashMap<>();
        ex.getBindingResult()
                .getFieldErrors()
                .forEach(e -> fields.putIfAbsent(e.getField(), e.getDefaultMessage()));
        return build(ErrorCode.VALIDATION_FAILED, "Request validation failed", fields, req);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleUnreadableBody(HttpServletRequest req) {
        return build(
                ErrorCode.VALIDATION_FAILED,
                "Request body is missing, malformed or has a value of the wrong type",
                Map.of(),
                req);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> handleTypeMismatch(
            MethodArgumentTypeMismatchException ex, HttpServletRequest req) {
        return build(
                ErrorCode.VALIDATION_FAILED,
                "Invalid value for '" + ex.getName() + "'",
                Map.of(),
                req);
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<ApiError> handleMissingHeader(
            MissingRequestHeaderException ex, HttpServletRequest req) {
        return build(
                ErrorCode.VALIDATION_FAILED,
                "Header '" + ex.getHeaderName() + "' is required",
                Map.of(),
                req);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiError> handleUnknownPath(HttpServletRequest req) {
        return build(ErrorCode.NOT_FOUND, "No such resource", Map.of(), req);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiError> handleWrongMethod(HttpServletRequest req) {
        return build(ErrorCode.METHOD_NOT_ALLOWED, "Method not allowed", Map.of(), req);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiError> handleWrongMediaType(HttpServletRequest req) {
        return build(ErrorCode.UNSUPPORTED_MEDIA_TYPE, "Send application/json", Map.of(), req);
    }

    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    public ResponseEntity<ApiError> handleNotAcceptable(HttpServletRequest req) {
        return build(ErrorCode.NOT_ACCEPTABLE, "Only application/json is served", Map.of(), req);
    }

    /** A lock wait timed out or no connection was free; nothing was saved, so retrying is safe. */
    @ExceptionHandler({
        PessimisticLockingFailureException.class,
        QueryTimeoutException.class,
        CannotCreateTransactionException.class
    })
    public ResponseEntity<ApiError> handleBusy(Exception ex, HttpServletRequest req) {
        log.warn("Database busy: {}", ex.getClass().getSimpleName());
        ResponseEntity<ApiError> error =
                build(ErrorCode.SERVICE_BUSY, "The service is busy, try again", Map.of(), req);
        return ResponseEntity.status(error.getStatusCode())
                .headers(error.getHeaders())
                .header(HttpHeaders.RETRY_AFTER, "1")
                .body(error.getBody());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleUnexpected(Exception ex, HttpServletRequest req) {
        log.error("Unhandled error", ex);
        return build(ErrorCode.INTERNAL_ERROR, "Something went wrong", Map.of(), req);
    }

    private ResponseEntity<ApiError> build(
            ErrorCode code, String message, Map<String, Object> details, HttpServletRequest req) {
        ApiError body =
                new ApiError(
                        code.getStatus().value(),
                        code,
                        message,
                        details,
                        MDC.get(RequestIdFilter.MDC_KEY),
                        OffsetDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS),
                        req.getRequestURI());
        return ResponseEntity.status(code.getStatus())
                .contentType(MediaType.APPLICATION_JSON)
                .body(body);
    }
}
