package in.tdb.parking.window;

import in.tdb.parking.common.BaseEntity;
import in.tdb.parking.common.error.BusinessException;
import in.tdb.parking.common.error.ErrorCode;
import in.tdb.parking.ground.ParkingGround;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Map;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** A bookable time slot. Date and times are IST. */
@Entity
@Table(name = "parking_window")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ParkingWindow extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ground_id")
    private ParkingGround ground;

    private LocalDate windowDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private int capacity;
    private int sold;

    public ParkingWindow(
            ParkingGround ground,
            LocalDate windowDate,
            LocalTime startTime,
            LocalTime endTime,
            int capacity) {
        this.ground = ground;
        this.windowDate = windowDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.capacity = capacity;
    }

    public int remaining() {
        return capacity - sold;
    }

    public LocalDateTime startsAt() {
        return windowDate.atTime(startTime);
    }

    public LocalDateTime endsAt() {
        return windowDate.atTime(endTime);
    }

    public boolean hasStarted(LocalDateTime now) {
        return !now.isBefore(startsAt());
    }

    public void sell(int spaces) {
        if (spaces > remaining()) {
            throw new BusinessException(
                    ErrorCode.INSUFFICIENT_SPACES,
                    "Requested %d spaces but only %d remain in this window"
                            .formatted(spaces, remaining()),
                    Map.of("requested", spaces, "remaining", remaining()));
        }
        sold += spaces;
    }
}
