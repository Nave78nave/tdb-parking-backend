package in.tdb.parking.window.contract;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;

/** {@code tatkalOpensAt} is IST, and null when the window has no tatkal. */
public record AvailabilityResponse(
        int generalRemaining,
        int tatkalRemaining,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm") LocalDateTime tatkalOpensAt,
        boolean tatkalOpen) {}
