package in.tdb.parking.common.error;

import java.time.OffsetDateTime;
import java.util.Map;

/** The one error body returned by every endpoint. */
public record ApiError(
        int status,
        ErrorCode code,
        String message,
        Map<String, Object> details,
        String requestId,
        OffsetDateTime timestamp,
        String path) {}
