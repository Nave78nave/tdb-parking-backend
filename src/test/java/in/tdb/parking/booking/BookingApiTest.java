package in.tdb.parking.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import in.tdb.parking.support.ApiTestSupport;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class BookingApiTest extends ApiTestSupport {

    @Test
    void book_threeSpacesInWindowOfTen_leavesSeven() throws Exception {
        String window = createWindow(10);

        String bookingId =
                payload(book(window, 3).andExpect(status().isCreated())).get("id").asText();

        assertThat(remaining(window)).isEqualTo(7);
        mvc.perform(get("/api/bookings/" + bookingId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.payload.spaces").value(3));
    }

    @Test
    void book_moreThanRemaining_isRejectedAndSellsNothing() throws Exception {
        String window = createWindow(2);

        book(window, 3)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_SPACES"))
                .andExpect(jsonPath("$.details.remaining").value(2));

        assertThat(remaining(window)).isEqualTo(2);
    }

    @Test
    void book_messyPhoneAndVehicle_areStoredNormalised() throws Exception {
        String window = createWindow(10);

        book(window, "098765 43210", List.of("kl 07-cd 5678"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.payload.phone").value("+919876543210"))
                .andExpect(jsonPath("$.payload.vehicles", contains("KL07CD5678")));
    }

    @Test
    void book_invalidFields_returnsFieldDetails() throws Exception {
        String window = createWindow(10);

        book(window, uniquePhone(), List.of())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.details.vehicles").exists())
                .andExpect(jsonPath("$.requestId").exists())
                .andExpect(jsonPath("$.path").value("/api/windows/" + window + "/bookings"));
        book(window, "12345", uniqueVehicles(1))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.phone").exists());
        book(window, uniquePhone(), List.of("KL01AB1234", "kl 01 ab 1234"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details['vehicles[1]']").value("listed more than once"));
    }

    @Test
    void book_samePhoneOrVehicleTwice_isRejectedUntilWindowEnds() throws Exception {
        String ground = createGround();
        String morning = createWindow(ground, "06:00", 10);
        String later = createWindow(ground, "12:00", 10);
        String phone = uniquePhone();
        List<String> vehicle = uniqueVehicles(1);
        book(morning, phone, vehicle).andExpect(status().isCreated());

        book(later, phone, uniqueVehicles(1))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ACTIVE_BOOKING_EXISTS"));
        book(later, uniquePhone(), vehicle).andExpect(status().isConflict());
        assertThat(remaining(later)).isEqualTo(10);

        clock.set(WINDOW_DATE + "T08:00:00");
        book(later, phone, vehicle).andExpect(status().isCreated());
    }

    @Test
    void book_unknownField_isRejectedAndSellsNothing() throws Exception {
        String window = createWindow(10);

        mvc.perform(
                        post("/api/windows/" + window + "/bookings")
                                .header("Idempotency-Key", UUID.randomUUID().toString())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {"pilgrimName":"Ravi","phone":"9847012345",
                                         "vehicles":["KL01AB1234"],"spaces":5}
                                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.spaces").value("unknown field"));

        assertThat(remaining(window)).isEqualTo(10);
    }

    @Test
    void book_startedWindow_isRejected() throws Exception {
        String window = createWindow(10);
        clock.set(WINDOW_DATE + "T06:00:00");

        book(window, 1)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("WINDOW_STARTED"));
    }

    @Test
    void errors_unknownOrMalformedRequests_shareOneShape() throws Exception {
        mvc.perform(get("/api/bookings/" + UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("BOOKING_NOT_FOUND"));
        mvc.perform(get("/api/bookings/not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        mvc.perform(get("/api/grounds").accept(MediaType.APPLICATION_XML))
                .andExpect(status().isNotAcceptable())
                .andExpect(jsonPath("$.code").value("NOT_ACCEPTABLE"));
        mvc.perform(get("/api/nothing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
        mvc.perform(post("/api/grounds").contentType(MediaType.APPLICATION_JSON).content("{broken"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }
}
