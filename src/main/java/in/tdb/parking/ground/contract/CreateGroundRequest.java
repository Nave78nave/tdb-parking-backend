package in.tdb.parking.ground.contract;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CreateGroundRequest {

    @NotNull
    @Pattern(regexp = "[A-Z]{2,5}", message = "must be 2 to 5 capital letters")
    private String code;

    @NotBlank
    @Size(max = 100)
    private String name;

    @NotBlank
    @Size(max = 100)
    private String baseCamp;

    @NotNull
    @Min(1)
    @Max(10000)
    private Integer totalSpaces;

    @NotNull
    @Min(15)
    @Max(1440)
    private Integer defaultWindowMinutes;
}
