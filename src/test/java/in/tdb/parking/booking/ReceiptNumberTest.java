package in.tdb.parking.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import in.tdb.parking.support.ApiTestSupport;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.ResultActions;

/** Not transactional: numbers are only issued for committed bookings. */
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:receipts;DB_CLOSE_DELAY=-1")
class ReceiptNumberTest extends ApiTestSupport {

    @Test
    void book_eitherSideOfFirstApril_startsANewSequence() throws Exception {
        String ground = createGround();
        clock.set("2027-03-31T10:00:00");
        String window = windowOn(ground, "2027-04-05", "06:00", 10);
        assertThat(receipt(book(window, 1))).isEqualTo(ground + "/2026-27/000001");

        clock.set("2027-03-31T23:59:59");
        assertThat(receipt(book(window, 1))).isEqualTo(ground + "/2026-27/000002");

        clock.set("2027-04-01T00:00:00");
        assertThat(receipt(book(window, 1))).isEqualTo(ground + "/2027-28/000001");
    }

    @Test
    void book_twoGrounds_haveIndependentSequences() throws Exception {
        String first = createGround();
        String second = createGround();
        String firstWindow = createWindow(first, "06:00", 10);
        String secondWindow = createWindow(second, "06:00", 10);

        assertThat(receipt(book(firstWindow, 1))).isEqualTo(first + "/2026-27/000001");
        assertThat(receipt(book(firstWindow, 1))).isEqualTo(first + "/2026-27/000002");
        assertThat(receipt(book(secondWindow, 1))).isEqualTo(second + "/2026-27/000001");
    }

    @Test
    void book_fiftyAtOnceOnOneGround_numbersRunWithoutGapsOrRepeats() throws Exception {
        String ground = createGround();
        List<String> windows =
                List.of(createWindow(ground, "06:00", 100), createWindow(ground, "12:00", 100));
        AtomicInteger next = new AtomicInteger();

        List<String> receipts =
                BookingConcurrencyTest.runTogether(
                        50, () -> receipt(book(windows.get(next.getAndIncrement() % 2), 1)));

        assertThat(receipts)
                .containsExactlyInAnyOrderElementsOf(
                        IntStream.rangeClosed(1, 50)
                                .mapToObj(n -> "%s/2026-27/%06d".formatted(ground, n))
                                .toList());
    }

    @Test
    void book_rejectedRequest_usesNoNumber() throws Exception {
        String ground = createGround();
        String window = createWindow(ground, "06:00", 2);
        assertThat(receipt(book(window, 1))).endsWith("/000001");

        book(window, 2).andExpect(status().isConflict());

        assertThat(receipt(book(window, 1))).endsWith("/000002");
    }

    @Test
    void book_resentRequest_keepsTheSameNumber() throws Exception {
        String window = createWindow(10);
        String key = UUID.randomUUID().toString();
        String phone = uniquePhone();
        List<String> vehicles = uniqueVehicles(1);

        String first = receipt(bookWithKey(key, window, phone, vehicles));

        assertThat(receipt(bookWithKey(key, window, phone, vehicles))).isEqualTo(first);
        assertThat(receipt(book(window, 1))).endsWith("/000002");
    }

    private String receipt(ResultActions result) throws Exception {
        return payload(result.andExpect(status().isCreated())).get("receiptNo").asText();
    }

    private String windowOn(String ground, String date, String start, int capacity)
            throws Exception {
        ResultActions created =
                postJson(
                        "/api/grounds/" + ground + "/windows",
                        Map.of("date", date, "startTime", start, "capacity", capacity));
        return payload(created.andExpect(status().isCreated())).get("id").asText();
    }
}
