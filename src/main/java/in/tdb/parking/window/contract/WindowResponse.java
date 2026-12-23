package in.tdb.parking.window.contract;

import com.fasterxml.jackson.annotation.JsonFormat;
import in.tdb.parking.window.model.ParkingWindow;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record WindowResponse(
        UUID id,
        String groundCode,
        LocalDate date,
        @JsonFormat(pattern = "HH:mm") LocalTime startTime,
        @JsonFormat(pattern = "HH:mm") LocalTime endTime,
        int capacity,
        int sold,
        int remaining,
        boolean tatkalEnabled) {

    public static WindowResponse from(ParkingWindow window, int remaining) {
        return new WindowResponse(
                window.getId(),
                window.getGround().getCode(),
                window.getWindowDate(),
                window.getStartTime(),
                window.getEndTime(),
                window.getCapacity(),
                window.getSold() + window.getTatkalSold(),
                remaining,
                window.isTatkalEnabled());
    }
}
