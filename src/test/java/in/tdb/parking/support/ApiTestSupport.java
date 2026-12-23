package in.tdb.parking.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@Import(ApiTestSupport.ClockOverride.class)
public abstract class ApiTestSupport {

    protected static final String NOW = "2027-01-05T10:00:00";
    protected static final String WINDOW_DATE = "2027-01-10";

    private static final AtomicInteger SEQUENCE = new AtomicInteger();

    @TestConfiguration
    static class ClockOverride {
        @Bean
        @Primary
        MutableClock mutableClock() {
            MutableClock clock = new MutableClock();
            clock.set(NOW);
            return clock;
        }
    }

    @Autowired protected MockMvc mvc;
    @Autowired protected ObjectMapper json;
    @Autowired protected MutableClock clock;

    @BeforeEach
    void resetClock() {
        clock.set(NOW);
    }

    protected ResultActions postJson(String url, Object body) throws Exception {
        return mvc.perform(
                post(url)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(body)));
    }

    protected String createGround() throws Exception {
        String code = uniqueCode();
        postJson(
                        "/api/grounds",
                        Map.of(
                                "code",
                                code,
                                "name",
                                "Nilakkal Ground",
                                "baseCamp",
                                "Nilakkal",
                                "totalSpaces",
                                500,
                                "defaultWindowMinutes",
                                120))
                .andExpect(status().isCreated());
        return code;
    }

    protected String createWindow(int capacity) throws Exception {
        return createWindow(createGround(), "06:00", capacity);
    }

    protected String createWindow(String groundCode, String startTime, int capacity)
            throws Exception {
        ResultActions result =
                postJson(
                                "/api/grounds/" + groundCode + "/windows",
                                Map.of(
                                        "date", WINDOW_DATE,
                                        "startTime", startTime,
                                        "capacity", capacity))
                        .andExpect(status().isCreated());
        return payload(result).get("id").asText();
    }

    protected ResultActions book(String windowId, String phone, List<String> vehicles)
            throws Exception {
        return bookWithKey(UUID.randomUUID().toString(), windowId, phone, vehicles);
    }

    protected ResultActions bookWithKey(
            String key, String windowId, String phone, List<String> vehicles) throws Exception {
        Map<String, Object> body =
                Map.of("pilgrimName", "Ravi Kumar", "phone", phone, "vehicles", vehicles);
        return mvc.perform(
                post("/api/windows/" + windowId + "/bookings")
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(body)));
    }

    protected ResultActions book(String windowId, int spaces) throws Exception {
        return book(windowId, uniquePhone(), uniqueVehicles(spaces));
    }

    protected JsonNode payload(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsString()).get("payload");
    }

    protected int remaining(String windowId) throws Exception {
        return payload(mvc.perform(get("/api/windows/" + windowId))).get("remaining").asInt();
    }

    public static String uniquePhone() {
        return "98%08d".formatted(SEQUENCE.incrementAndGet());
    }

    public static List<String> uniqueVehicles(int count) {
        return java.util.stream.IntStream.range(0, count)
                .mapToObj(i -> "KL01AB%04d".formatted(SEQUENCE.incrementAndGet() % 10000))
                .toList();
    }

    private static String uniqueCode() {
        int n = SEQUENCE.incrementAndGet();
        return "G" + (char) ('A' + (n / 26) % 26) + (char) ('A' + n % 26);
    }
}
