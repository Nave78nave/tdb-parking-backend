package in.tdb.parking.booking.contract;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class BookingRequest {

    @NotBlank
    @Size(max = 100)
    private String pilgrimName;

    @NotBlank
    @Size(max = 20)
    private String phone;

    @NotEmpty
    @Size(max = 10, message = "at most 10 vehicles per booking")
    private List<@NotNull @Size(max = 20) String> vehicles;
}
