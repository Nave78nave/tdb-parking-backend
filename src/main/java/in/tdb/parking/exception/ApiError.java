package in.tdb.parking.exception;

import java.time.OffsetDateTime;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** The one error body returned by every endpoint. */
@Getter
@AllArgsConstructor
public class ApiError {

    private int status;

    private ErrorCode code;

    private String message;

    private Map<String, Object> details;

    private String requestId;

    private OffsetDateTime timestamp;

    private String path;
}
