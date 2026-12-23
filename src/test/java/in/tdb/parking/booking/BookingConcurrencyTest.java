package in.tdb.parking.booking;

import static org.assertj.core.api.Assertions.assertThat;

import in.tdb.parking.support.ApiTestSupport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;

/** Not transactional: every request must commit for the others to see it. */
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:concurrency;DB_CLOSE_DELAY=-1")
class BookingConcurrencyTest extends ApiTestSupport {

    @Autowired private JdbcTemplate jdbc;

    @Test
    void book_fiftyAtOnceForTenSpaces_exactlyTenSucceed() throws Exception {
        String window = createWindow(10);

        List<Integer> statuses =
                runTogether(50, () -> book(window, 1).andReturn().getResponse().getStatus());

        assertThat(Collections.frequency(statuses, 201)).isEqualTo(10);
        assertThat(Collections.frequency(statuses, 409)).isEqualTo(40);
        assertThat(sold(window)).isEqualTo(10);
        assertThat(bookingRows(window)).isEqualTo(10);
    }

    @Test
    void book_samePhoneAtOnce_exactlyOneSucceeds() throws Exception {
        String window = createWindow(10);
        String phone = uniquePhone();

        List<Integer> statuses =
                runTogether(
                        20,
                        () ->
                                book(window, phone, uniqueVehicles(1))
                                        .andReturn()
                                        .getResponse()
                                        .getStatus());

        assertThat(Collections.frequency(statuses, 201)).isEqualTo(1);
        assertThat(Collections.frequency(statuses, 409)).isEqualTo(19);
        assertThat(sold(window)).isEqualTo(1);
    }

    private int sold(String windowId) {
        return jdbc.queryForObject(
                "select sold from parking_window where id = ?", Integer.class, windowId);
    }

    private int bookingRows(String windowId) {
        return jdbc.queryForObject(
                "select count(*) from booking where window_id = ?", Integer.class, windowId);
    }

    /** Starts every task from the same gate so that they overlap. */
    static <T> List<T> runTogether(int count, Callable<T> task) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(count);
        CountDownLatch gate = new CountDownLatch(1);
        try {
            List<Future<T>> futures = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                futures.add(
                        pool.submit(
                                () -> {
                                    gate.await();
                                    return task.call();
                                }));
            }
            gate.countDown();
            List<T> results = new ArrayList<>();
            for (Future<T> future : futures) {
                results.add(future.get(60, TimeUnit.SECONDS));
            }
            return results;
        } finally {
            pool.shutdownNow();
        }
    }
}
