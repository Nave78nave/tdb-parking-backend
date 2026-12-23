package in.tdb.parking.booking.model;

import in.tdb.parking.common.BaseEntity;
import in.tdb.parking.window.model.ParkingWindow;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "booking")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Booking extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "window_id")
    private ParkingWindow window;

    private String pilgrimName;
    private String phone;
    private int spaces;

    @Enumerated(EnumType.STRING)
    private BookingType bookingType;

    @Enumerated(EnumType.STRING)
    private BookingStatus status;

    private Instant createdAt;
    private Instant cancelledAt;
    private String receiptNo;

    @ElementCollection
    @CollectionTable(name = "booking_vehicle", joinColumns = @JoinColumn(name = "booking_id"))
    @OrderColumn(name = "position")
    @Column(name = "vehicle_reg")
    private List<String> vehicles = new ArrayList<>();

    public void assignReceipt(String number) {
        this.receiptNo = number;
    }

    /** One vehicle takes one space. */
    public Booking(
            ParkingWindow window,
            String pilgrimName,
            String phone,
            List<String> vehicles,
            BookingType bookingType,
            Instant now) {
        this.window = window;
        this.pilgrimName = pilgrimName;
        this.phone = phone;
        this.vehicles = new ArrayList<>(vehicles);
        this.spaces = vehicles.size();
        this.bookingType = bookingType;
        this.status = BookingStatus.CONFIRMED;
        this.createdAt = now;
    }
}
