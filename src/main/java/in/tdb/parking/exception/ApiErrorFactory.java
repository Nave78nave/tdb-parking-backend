package in.tdb.parking.exception;

import in.tdb.parking.common.RequestIdFilter;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ApiErrorFactory {

    private final Clock clock;

    public ApiError create(
            ErrorCode code, String message, Map<String, Object> details, String path) {
        return new ApiError(
                code.getStatus().value(),
                code,
                message,
                details,
                MDC.get(RequestIdFilter.MDC_KEY),
                OffsetDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS),
                path);
    }
}
