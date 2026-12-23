package in.tdb.parking.booking.contract;

import com.fasterxml.jackson.annotation.JsonFormat;
import in.tdb.parking.booking.model.BookingStatus;
import in.tdb.parking.booking.model.BookingType;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class BookingResponse {

    private UUID id;

    private String receiptNo;

    private UUID windowId;

    private String groundCode;

    private LocalDate date;

    @JsonFormat(pattern = "HH:mm")
    private LocalTime startTime;

    @JsonFormat(pattern = "HH:mm")
    private LocalTime endTime;

    private String pilgrimName;

    private String phone;

    private List<String> vehicles;

    private int spaces;

    private BookingType bookingType;

    private boolean refundable;

    private BookingStatus status;

    private Instant createdAt;

    private Instant cancelledAt;
}
