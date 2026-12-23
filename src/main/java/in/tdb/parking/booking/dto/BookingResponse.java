package in.tdb.parking.booking.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import in.tdb.parking.booking.Booking;
import in.tdb.parking.booking.BookingStatus;
import in.tdb.parking.booking.BookingType;
import in.tdb.parking.window.ParkingWindow;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public record BookingResponse(
        UUID id,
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
        BookingStatus status,
        Instant createdAt) {

    public static BookingResponse from(Booking booking) {
        ParkingWindow window = booking.getWindow();
        return new BookingResponse(
                booking.getId(),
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
                booking.getStatus(),
                booking.getCreatedAt());
    }
}
