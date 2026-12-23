package in.tdb.parking.common.error;

import java.util.Map;
import lombok.Getter;

/** A rejected request. The message and details are safe to return to the client. */
@Getter
public class BusinessException extends RuntimeException {

    private final ErrorCode code;
    private final transient Map<String, Object> details;

    public BusinessException(ErrorCode code, String message) {
        this(code, message, Map.of());
    }

    public BusinessException(ErrorCode code, String message, Map<String, Object> details) {
        super(message);
        this.code = code;
        this.details = details;
    }
}
