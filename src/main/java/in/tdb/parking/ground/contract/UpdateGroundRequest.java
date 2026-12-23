package in.tdb.parking.ground.contract;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Every field is optional; only those sent are changed. */
public record UpdateGroundRequest(
        @Size(max = 100) @Pattern(regexp = ".*\\S.*", message = "must not be blank") String name,
        @Size(max = 100) @Pattern(regexp = ".*\\S.*", message = "must not be blank")
                String baseCamp,
        @Min(1) @Max(10000) Integer totalSpaces,
        @Min(15) @Max(1440) Integer defaultWindowMinutes) {}
