package in.tdb.parking.ground.dto;

import in.tdb.parking.ground.GroundStatus;
import jakarta.validation.constraints.NotNull;

public record GroundStatusRequest(@NotNull GroundStatus status) {}
