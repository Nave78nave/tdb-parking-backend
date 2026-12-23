package in.tdb.parking.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import in.tdb.parking.support.ApiTestSupport;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** The window starts 10 Jan 06:00: tatkal opens 9 Jan 06:00 and unsold spaces return at 04:00. */
class TatkalTest extends ApiTestSupport {

    private static final String BEFORE_TATKAL = "2027-01-09T05:59:00";
    private static final String TATKAL_OPEN = "2027-01-09T07:00:00";
    private static final String AFTER_FALLBACK = "2027-01-10T04:00:00";

    @Test
    void cancel_late_sendsSpacesToTatkalAndNotGeneral() throws Exception {
        String window = fullWindowWithTatkal();
        String booking = bookingId(book(window, 3));

        clock.set(TATKAL_OPEN);
        cancel(booking);

        assertAvailability(window, 0, 3);
        book(window, 1).andExpect(jsonPath("$.code").value("INSUFFICIENT_SPACES"));
        tatkal(window, 1)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.payload.bookingType").value("TATKAL"))
                .andExpect(jsonPath("$.payload.refundable").value(false));
        assertAvailability(window, 0, 2);
    }

    @Test
    void cancel_beforeTatkalOpens_returnsSpacesToGeneral() throws Exception {
        String window = fullWindowWithTatkal();
        String booking = bookingId(book(window, 3));

        clock.set(BEFORE_TATKAL);
        cancel(booking);

        assertAvailability(window, 3, 0);
        tatkal(window, 1).andExpect(jsonPath("$.code").value("TATKAL_NOT_OPEN"));
    }

    @Test
    void cancel_lateOnWindowWithoutTatkal_returnsSpacesToGeneral() throws Exception {
        String window = createWindow(10);
        String booking = bookingId(book(window, 3));
        book(window, 7);

        clock.set(TATKAL_OPEN);
        cancel(booking);

        assertThat(remaining(window)).isEqualTo(3);
        tatkal(window, 1).andExpect(jsonPath("$.code").value("TATKAL_NOT_OPEN"));
    }

    @Test
    void book_unsoldTatkalAfterFallback_isSoldOnceOnly() throws Exception {
        String window = fullWindowWithTatkal();
        String booking = bookingId(book(window, 3));
        clock.set(TATKAL_OPEN);
        cancel(booking);

        clock.set(AFTER_FALLBACK);
        assertAvailability(window, 3, 3);
        book(window, 2).andExpect(status().isCreated());
        tatkal(window, 1).andExpect(status().isCreated());

        book(window, 1).andExpect(jsonPath("$.code").value("INSUFFICIENT_SPACES"));
        tatkal(window, 1).andExpect(jsonPath("$.code").value("TATKAL_FULL"));
        assertAvailability(window, 0, 0);
    }

    @Test
    void cancel_tatkalBooking_returnsTheSpaceToTatkal() throws Exception {
        String window = fullWindowWithTatkal();
        String booking = bookingId(book(window, 1));
        book(window, 2).andExpect(status().isCreated());
        clock.set(TATKAL_OPEN);
        cancel(booking);
        String tatkalBooking = bookingId(tatkal(window, 1));

        cancel(tatkalBooking);

        assertAvailability(window, 0, 1);
    }

    @Test
    void book_tatkalTenAtOnceForTwoSpaces_exactlyTwoSucceed() throws Exception {
        String window = fullWindowWithTatkal();
        String booking = bookingId(book(window, 2));
        clock.set(TATKAL_OPEN);
        cancel(booking);

        List<Integer> statuses =
                BookingConcurrencyTest.runTogether(
                        10, () -> tatkal(window, 1).andReturn().getResponse().getStatus());

        assertThat(Collections.frequency(statuses, 201)).isEqualTo(2);
        assertThat(Collections.frequency(statuses, 409)).isEqualTo(8);
    }

    @Test
    void book_tatkalWithTwoVehicles_isRejected() throws Exception {
        String window = fullWindowWithTatkal();
        clock.set(TATKAL_OPEN);

        tatkal(window, 2)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.vehicles").exists());
    }

    /** Capacity 10 with 7 already sold, leaving the test to book the last 3 or fewer. */
    private String fullWindowWithTatkal() throws Exception {
        ResultActions created =
                postJson(
                        "/api/grounds/" + createGround() + "/windows",
                        Map.of(
                                "date",
                                WINDOW_DATE,
                                "startTime",
                                "06:00",
                                "capacity",
                                10,
                                "tatkalEnabled",
                                true));
        String window = payload(created.andExpect(status().isCreated())).get("id").asText();
        book(window, 7).andExpect(status().isCreated());
        return window;
    }

    private ResultActions tatkal(String window, int vehicles) throws Exception {
        return mvc.perform(
                post("/api/windows/" + window + "/tatkal-bookings")
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                json.writeValueAsString(
                                        Map.of(
                                                "pilgrimName", "Ravi",
                                                "phone", uniquePhone(),
                                                "vehicles", uniqueVehicles(vehicles)))));
    }

    private void cancel(String bookingId) throws Exception {
        mvc.perform(post("/api/bookings/" + bookingId + "/cancel")).andExpect(status().isOk());
    }

    private String bookingId(ResultActions result) throws Exception {
        return payload(result.andExpect(status().isCreated())).get("id").asText();
    }

    private void assertAvailability(String window, int general, int tatkal) throws Exception {
        JsonNode availability =
                payload(mvc.perform(get("/api/windows/" + window + "/availability")));
        assertThat(availability.get("generalRemaining").asInt()).isEqualTo(general);
        assertThat(availability.get("tatkalRemaining").asInt()).isEqualTo(tatkal);
    }
}
