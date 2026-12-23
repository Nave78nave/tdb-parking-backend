package in.tdb.parking.window.model;

import in.tdb.parking.common.BaseEntity;
import in.tdb.parking.ground.model.ParkingGround;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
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

    /** Changed only by {@code WindowRepository.reserve}, never by saving the entity. */
    @Column(updatable = false)
    private int sold;

    private boolean tatkalEnabled;

    /** Spaces from late cancellations, offered to tatkal buyers. */
    @Column(updatable = false)
    private int tatkalAvailable;

    @Column(updatable = false)
    private int tatkalSold;

    public ParkingWindow(
            ParkingGround ground,
            LocalDate windowDate,
            LocalTime startTime,
            LocalTime endTime,
            int capacity,
            boolean tatkalEnabled) {
        this.ground = ground;
        this.windowDate = windowDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.capacity = capacity;
        this.tatkalEnabled = tatkalEnabled;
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
}
