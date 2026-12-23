package in.tdb.parking.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import in.tdb.parking.support.ApiTestSupport;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.ResultActions;

/** Not transactional: a resend must see what the first request committed. */
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:retries;DB_CLOSE_DELAY=-1")
class SafeRetryTest extends ApiTestSupport {

    @Autowired private JdbcTemplate jdbc;

    private final String key = UUID.randomUUID().toString();
    private final String phone = uniquePhone();
    private final List<String> vehicles = uniqueVehicles(2);

    @Test
    void book_sameRequestTwice_createsOneBookingAndRepeatsTheAnswer() throws Exception {
        String window = createWindow(10);

        MockHttpServletResponse first = answer(bookWithKey(key, window, phone, vehicles));
        MockHttpServletResponse second = answer(bookWithKey(key, window, phone, vehicles));

        assertThat(first.getStatus()).isEqualTo(201);
        assertThat(second.getStatus()).isEqualTo(201);
        assertThat(second.getContentAsString()).isEqualTo(first.getContentAsString());
        assertThat(second.getHeader("Location")).isEqualTo(first.getHeader("Location"));
        assertThat(bookingRows(window)).isEqualTo(1);
        assertThat(remaining(window)).isEqualTo(8);
    }

    @Test
    void book_sameRequestTenTimesAtOnce_createsOneBooking() throws Exception {
        String window = createWindow(10);

        List<String> answers =
                BookingConcurrencyTest.runTogether(
                        10,
                        () -> {
                            MockHttpServletResponse response =
                                    answer(bookWithKey(key, window, phone, vehicles));
                            return response.getStatus() + response.getContentAsString();
                        });

        assertThat(answers).containsOnly(answers.get(0)).first().asString().startsWith("201");
        assertThat(bookingRows(window)).isEqualTo(1);
    }

    @Test
    void book_keyReusedForDifferentDetails_isRejected() throws Exception {
        String window = createWindow(10);
        bookWithKey(key, window, phone, vehicles).andExpect(status().isCreated());

        bookWithKey(key, window, phone, uniqueVehicles(1))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_REUSED"));
        bookWithKey(key, createWindow(10), phone, vehicles)
                .andExpect(status().isUnprocessableEntity());
        assertThat(bookingRows(window)).isEqualTo(1);
    }

    @Test
    void book_rejectedRequestResent_repeatsTheRejectionEvenIfSpaceFreesUp() throws Exception {
        String window = createWindow(2);
        book(window, 2).andExpect(status().isCreated());
        MockHttpServletResponse first = answer(bookWithKey(key, window, phone, vehicles));

        jdbc.update("update parking_window set sold = 0 where id = ?", window);
        MockHttpServletResponse second = answer(bookWithKey(key, window, phone, vehicles));

        assertThat(first.getStatus()).isEqualTo(409);
        assertThat(second.getStatus()).isEqualTo(409);
        assertThat(second.getContentAsString()).isEqualTo(first.getContentAsString());
    }

    @Test
    void book_missingOrMalformedKey_isRejected() throws Exception {
        String window = createWindow(10);

        postJson(
                        "/api/windows/" + window + "/bookings",
                        Map.of("pilgrimName", "Ravi", "phone", phone, "vehicles", vehicles))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_REQUIRED"));
        bookWithKey("abc", window, phone, vehicles)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    private static MockHttpServletResponse answer(ResultActions result) {
        return result.andReturn().getResponse();
    }

    private int bookingRows(String windowId) {
        return jdbc.queryForObject(
                "select count(*) from booking where window_id = ?", Integer.class, windowId);
    }
}
