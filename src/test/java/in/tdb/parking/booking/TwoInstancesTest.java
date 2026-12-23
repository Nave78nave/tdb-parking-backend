package in.tdb.parking.booking;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import in.tdb.parking.ParkingApplication;
import in.tdb.parking.support.ApiTestSupport;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

/** Two complete copies of the application, sharing nothing but the database file. */
class TwoInstancesTest {

    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper json = new ObjectMapper();

    @Test
    void book_fiftyAcrossTwoInstances_sellsExactlyTen(@TempDir Path directory) throws Exception {
        String url = "jdbc:h2:file:" + directory.resolve("shared") + ";AUTO_SERVER=TRUE";

        try (ConfigurableApplicationContext first = start(url);
                ConfigurableApplicationContext second = start(url)) {
            String a = baseUrl(first);
            String b = baseUrl(second);
            String window = createWindow(a, 10);
            AtomicInteger next = new AtomicInteger();

            List<Integer> statuses =
                    BookingConcurrencyTest.runTogether(
                            50, () -> book(next.getAndIncrement() % 2 == 0 ? a : b, window));

            assertThat(Collections.frequency(statuses, 201)).isEqualTo(10);
            assertThat(Collections.frequency(statuses, 409)).isEqualTo(40);
            String body =
                    send(HttpRequest.newBuilder(URI.create(b + "/api/windows/" + window))).body();
            assertThat(json.readTree(body).at("/payload/sold").asInt()).isEqualTo(10);
        }
    }

    private static ConfigurableApplicationContext start(String databaseUrl) {
        return new SpringApplicationBuilder(ParkingApplication.class)
                .run("--server.port=0", "--spring.datasource.url=" + databaseUrl);
    }

    private static String baseUrl(ConfigurableApplicationContext context) {
        return "http://localhost:" + context.getEnvironment().getProperty("local.server.port");
    }

    private String createWindow(String baseUrl, int capacity) throws Exception {
        post(
                baseUrl + "/api/grounds",
                """
                {"code":"NLK","name":"Nilakkal","baseCamp":"Nilakkal",
                 "totalSpaces":500,"defaultWindowMinutes":120}
                """);
        String body =
                post(
                                baseUrl + "/api/grounds/NLK/windows",
                                """
                                {"date":"%s","startTime":"06:00","capacity":%d}
                                """
                                        .formatted(LocalDate.now().plusDays(5), capacity))
                        .body();
        return json.readTree(body).at("/payload/id").asText();
    }

    private int book(String baseUrl, String window) throws Exception {
        String body =
                """
                {"pilgrimName":"Ravi","phone":"%s","vehicles":["%s"]}
                """
                        .formatted(
                                ApiTestSupport.uniquePhone(),
                                ApiTestSupport.uniqueVehicles(1).get(0));
        return post(baseUrl + "/api/windows/" + window + "/bookings", body).statusCode();
    }

    private HttpResponse<String> post(String url, String body)
            throws IOException, InterruptedException {
        return send(
                HttpRequest.newBuilder(URI.create(url))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(body)));
    }

    private HttpResponse<String> send(HttpRequest.Builder request)
            throws IOException, InterruptedException {
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
}
