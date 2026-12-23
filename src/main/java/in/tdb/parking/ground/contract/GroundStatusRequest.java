package in.tdb.parking.ground.contract;

import in.tdb.parking.ground.model.GroundStatus;
import jakarta.validation.constraints.NotNull;

public record GroundStatusRequest(@NotNull GroundStatus status) {}
