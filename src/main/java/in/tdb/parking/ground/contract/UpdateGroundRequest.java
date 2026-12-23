package in.tdb.parking.ground.contract;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Every field is optional; only those sent are changed. */
@Getter
@Setter
@NoArgsConstructor
public class UpdateGroundRequest {

    @Size(max = 100)
    @Pattern(regexp = ".*\\S.*", message = "must not be blank")
    private String name;

    @Size(max = 100)
    @Pattern(regexp = ".*\\S.*", message = "must not be blank")
    private String baseCamp;

    @Min(1)
    @Max(10000)
    private Integer totalSpaces;

    @Min(15)
    @Max(1440)
    private Integer defaultWindowMinutes;
}
