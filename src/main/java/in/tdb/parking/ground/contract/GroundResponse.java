package in.tdb.parking.ground.contract;

import in.tdb.parking.ground.model.GroundStatus;
import in.tdb.parking.ground.model.ParkingGround;

public record GroundResponse(
        String code,
        String name,
        String baseCamp,
        int totalSpaces,
        int defaultWindowMinutes,
        GroundStatus status) {

    public static GroundResponse from(ParkingGround ground) {
        return new GroundResponse(
                ground.getCode(),
                ground.getName(),
                ground.getBaseCamp(),
                ground.getTotalSpaces(),
                ground.getDefaultWindowMinutes(),
                ground.getStatus());
    }
}
