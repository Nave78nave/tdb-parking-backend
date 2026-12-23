package in.tdb.parking.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import in.tdb.parking.support.ApiTestSupport;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

class CancellationTest extends ApiTestSupport {

    @Test
    void cancel_threeSpaceBookingInFullWindow_freesThreeSpaces() throws Exception {
        String window = createWindow(10);
        String booking = bookingId(book(window, 3));
        book(window, 7).andExpect(status().isCreated());

        cancel(booking)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.payload.status").value("CANCELLED"))
                .andExpect(jsonPath("$.payload.cancelledAt").exists());

        assertThat(remaining(window)).isEqualTo(3);
    }

    @Test
    void cancel_afterWindowStarted_isRejected() throws Exception {
        String window = createWindow(10);
        String booking = bookingId(book(window, 3));
        clock.set(WINDOW_DATE + "T06:00:00");

        cancel(booking)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("WINDOW_STARTED"));

        assertThat(remaining(window)).isEqualTo(7);
    }

    @Test
    void cancel_twice_succeedsBothTimesAndFreesOnce() throws Exception {
        String window = createWindow(10);
        String booking = bookingId(book(window, 3));
        book(window, 2).andExpect(status().isCreated());

        cancel(booking).andExpect(status().isOk());
        cancel(booking)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.payload.status").value("CANCELLED"));

        assertThat(remaining(window)).isEqualTo(8);
    }

    @Test
    void cancel_tenTimesAtOnce_freesOnce() throws Exception {
        String window = createWindow(10);
        String booking = bookingId(book(window, 3));
        book(window, 2).andExpect(status().isCreated());

        List<Integer> statuses =
                BookingConcurrencyTest.runTogether(
                        10, () -> cancel(booking).andReturn().getResponse().getStatus());

        assertThat(statuses).containsOnly(200);
        assertThat(remaining(window)).isEqualTo(8);
    }

    @Test
    void cancel_thenBookAgain_samePhoneAndVehicleAreAccepted() throws Exception {
        String window = createWindow(10);
        String phone = uniquePhone();
        List<String> vehicle = uniqueVehicles(1);
        cancel(bookingId(book(window, phone, vehicle))).andExpect(status().isOk());

        book(window, phone, vehicle).andExpect(status().isCreated());
    }

    @Test
    void cancel_unknownBooking_isNotFound() throws Exception {
        cancel(UUID.randomUUID().toString())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("BOOKING_NOT_FOUND"));
    }

    private ResultActions cancel(String bookingId) throws Exception {
        return mvc.perform(post("/api/bookings/" + bookingId + "/cancel"));
    }

    private String bookingId(ResultActions result) throws Exception {
        return payload(result.andExpect(status().isCreated())).get("id").asText();
    }
}
