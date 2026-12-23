package in.tdb.parking.booking.contract;

import com.fasterxml.jackson.annotation.JsonFormat;
import in.tdb.parking.booking.model.Booking;
import in.tdb.parking.booking.model.BookingStatus;
import in.tdb.parking.booking.model.BookingType;
import in.tdb.parking.window.model.ParkingWindow;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public record BookingResponse(
        UUID id,
        String receiptNo,
        UUID windowId,
        String groundCode,
        LocalDate date,
        @JsonFormat(pattern = "HH:mm") LocalTime startTime,
        @JsonFormat(pattern = "HH:mm") LocalTime endTime,
        String pilgrimName,
        String phone,
        List<String> vehicles,
        int spaces,
        BookingType bookingType,
        boolean refundable,
        BookingStatus status,
        Instant createdAt,
        Instant cancelledAt) {

    public static BookingResponse from(Booking booking) {
        ParkingWindow window = booking.getWindow();
        return new BookingResponse(
                booking.getId(),
                booking.getReceiptNo(),
                window.getId(),
                window.getGround().getCode(),
                window.getWindowDate(),
                window.getStartTime(),
                window.getEndTime(),
                booking.getPilgrimName(),
                booking.getPhone(),
                List.copyOf(booking.getVehicles()),
                booking.getSpaces(),
                booking.getBookingType(),
                booking.getBookingType() != BookingType.TATKAL,
                booking.getStatus(),
                booking.getCreatedAt(),
                booking.getCancelledAt());
    }
}
