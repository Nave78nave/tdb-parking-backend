package in.tdb.parking.window.contract;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** End time is optional and defaults to start plus the ground's default duration. */
@Getter
@Setter
@NoArgsConstructor
public class CreateWindowRequest {

    @NotNull private LocalDate date;

    @NotNull private LocalTime startTime;

    private LocalTime endTime;

    @NotNull
    @Min(1)
    @Max(10000)
    private Integer capacity;

    private Boolean tatkalEnabled;
}
