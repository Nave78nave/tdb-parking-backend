package in.tdb.parking.ground.contract;

import in.tdb.parking.ground.model.GroundStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class GroundStatusRequest {

    @NotNull private GroundStatus status;
}
