package in.tdb.parking.booking;

import static org.assertj.core.api.Assertions.assertThat;

import in.tdb.parking.support.ApiTestSupport;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

/** With the settings the application ships with. */
@TestPropertySource(
        properties = {
            "spring.datasource.url=jdbc:h2:mem:defaults;DB_CLOSE_DELAY=-1",
            "parking.one-active-booking.enabled=false"
        })
class DefaultSettingsTest extends ApiTestSupport {

    @Test
    void book_fiftyIdenticalPilgrimsAtOnce_exactlyTenSucceed() throws Exception {
        String window = createWindow(10);
        String phone = uniquePhone();
        List<String> vehicle = uniqueVehicles(1);

        List<Integer> statuses =
                BookingConcurrencyTest.runTogether(
                        50,
                        () -> book(window, phone, vehicle).andReturn().getResponse().getStatus());

        assertThat(Collections.frequency(statuses, 201)).isEqualTo(10);
        assertThat(Collections.frequency(statuses, 409)).isEqualTo(40);
        assertThat(remaining(window)).isZero();
    }
}
