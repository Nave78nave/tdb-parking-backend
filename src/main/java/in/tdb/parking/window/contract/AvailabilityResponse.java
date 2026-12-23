package in.tdb.parking.window.contract;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** {@code tatkalOpensAt} is IST, and null when the window has no tatkal. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AvailabilityResponse {

    private int generalRemaining;

    private int tatkalRemaining;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime tatkalOpensAt;

    private boolean tatkalOpen;
}
