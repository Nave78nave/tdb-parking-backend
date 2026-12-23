package in.tdb.parking.common;

import static org.assertj.core.api.Assertions.assertThat;

import in.tdb.parking.common.util.PhoneNormalizer;
import in.tdb.parking.common.util.VehicleRegNormalizer;
import org.junit.jupiter.api.Test;

class NormalizerTest {

    @Test
    void vehicle_stateAndBharatSeries_areAccepted() {
        assertThat(VehicleRegNormalizer.normalize("kl-05 ef 9012")).contains("KL05EF9012");
        assertThat(VehicleRegNormalizer.normalize("22 BH 1234 AA")).contains("22BH1234AA");
        assertThat(VehicleRegNormalizer.normalize("HELLO")).isEmpty();
    }

    @Test
    void phone_withOrWithoutPrefix_isStoredTheSameWay() {
        assertThat(PhoneNormalizer.normalize("+91 98470-12345")).contains("+919847012345");
        assertThat(PhoneNormalizer.normalize("9847012345")).contains("+919847012345");
        assertThat(PhoneNormalizer.normalize("1234567890")).isEmpty();
    }
}
