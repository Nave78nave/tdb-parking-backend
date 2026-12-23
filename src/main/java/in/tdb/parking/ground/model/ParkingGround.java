package in.tdb.parking.ground.model;

import in.tdb.parking.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "parking_ground")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ParkingGround extends BaseEntity {

    private String code;
    private String name;
    private String baseCamp;
    private int totalSpaces;
    private int defaultWindowMinutes;

    @Enumerated(EnumType.STRING)
    private GroundStatus status;

    private Instant createdAt;
    private Instant updatedAt;

    public ParkingGround(
            String code,
            String name,
            String baseCamp,
            int totalSpaces,
            int defaultWindowMinutes,
            Instant now) {
        this.code = code;
        this.name = name;
        this.baseCamp = baseCamp;
        this.totalSpaces = totalSpaces;
        this.defaultWindowMinutes = defaultWindowMinutes;
        this.status = GroundStatus.ACTIVE;
        this.createdAt = now;
        this.updatedAt = now;
    }

    /** Applies the supplied values; a null leaves the current value. The code never changes. */
    public void update(
            String newName,
            String newBaseCamp,
            Integer newTotalSpaces,
            Integer newDefaultWindowMinutes,
            Instant now) {
        name = newName != null ? newName : name;
        baseCamp = newBaseCamp != null ? newBaseCamp : baseCamp;
        totalSpaces = newTotalSpaces != null ? newTotalSpaces : totalSpaces;
        defaultWindowMinutes =
                newDefaultWindowMinutes != null ? newDefaultWindowMinutes : defaultWindowMinutes;
        updatedAt = now;
    }

    public void changeStatus(GroundStatus newStatus, Instant now) {
        status = newStatus;
        updatedAt = now;
    }

    public boolean isActive() {
        return status == GroundStatus.ACTIVE;
    }
}
