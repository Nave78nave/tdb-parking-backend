package in.tdb.parking.booking.model;

import in.tdb.parking.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Marks a phone or vehicle as holding a booking until its window ends. */
@Entity
@Table(name = "active_hold")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ActiveHold extends BaseEntity {

    public enum KeyType {
        PHONE,
        VEHICLE
    }

    @Enumerated(EnumType.STRING)
    private KeyType keyType;

    private String keyValue;
    private UUID bookingId;
    private Instant expiresAt;

    public ActiveHold(KeyType keyType, String keyValue, UUID bookingId, Instant expiresAt) {
        this.keyType = keyType;
        this.keyValue = keyValue;
        this.bookingId = bookingId;
        this.expiresAt = expiresAt;
    }
}
