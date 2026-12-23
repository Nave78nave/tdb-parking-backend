package in.tdb.parking.window;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import in.tdb.parking.support.ApiTestSupport;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class WindowApiTest extends ApiTestSupport {

    @Test
    void create_overlappingWindow_isRejected() throws Exception {
        String ground = createGround();
        createWindow(ground, "06:00", 10);

        window(ground, WINDOW_DATE, "07:00", 10)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("WINDOW_OVERLAP"));
    }

    @Test
    void create_badCapacityDateOrTime_isRejected() throws Exception {
        String ground = createGround();

        window(ground, WINDOW_DATE, "06:00", 0).andExpect(status().isBadRequest());
        window(ground, WINDOW_DATE, "06:00", 501)
                .andExpect(jsonPath("$.code").value("CAPACITY_EXCEEDS_GROUND"));
        window(ground, "2027-01-04", "06:00", 10).andExpect(jsonPath("$.details.date").exists());
        window(ground, "2027-12-01", "06:00", 10).andExpect(jsonPath("$.details.date").exists());
        window(ground, WINDOW_DATE, "23:00", 10).andExpect(jsonPath("$.details.endTime").exists());
    }

    @Test
    void create_onInactiveGround_isRejected() throws Exception {
        String ground = createGround();
        mvc.perform(
                        patch("/api/grounds/" + ground + "/status")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"status\":\"INACTIVE\"}"))
                .andExpect(status().isOk());

        window(ground, WINDOW_DATE, "06:00", 10)
                .andExpect(jsonPath("$.code").value("GROUND_INACTIVE"));
    }

    private org.springframework.test.web.servlet.ResultActions window(
            String ground, String date, String start, int capacity) throws Exception {
        return postJson(
                "/api/grounds/" + ground + "/windows",
                Map.of("date", date, "startTime", start, "capacity", capacity));
    }
}
