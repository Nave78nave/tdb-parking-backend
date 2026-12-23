package in.tdb.parking.window.contract;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalTime;

/** End time is optional and defaults to start plus the ground's default duration. */
public record CreateWindowRequest(
        @NotNull LocalDate date,
        @NotNull LocalTime startTime,
        LocalTime endTime,
        @NotNull @Min(1) @Max(10000) Integer capacity,
        Boolean tatkalEnabled) {}
