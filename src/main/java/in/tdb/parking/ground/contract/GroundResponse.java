package in.tdb.parking.ground.contract;

import in.tdb.parking.ground.model.GroundStatus;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class GroundResponse {

    private String code;

    private String name;

    private String baseCamp;

    private int totalSpaces;

    private int defaultWindowMinutes;

    private GroundStatus status;
}
