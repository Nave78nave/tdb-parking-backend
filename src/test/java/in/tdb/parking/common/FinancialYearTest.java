package in.tdb.parking.common;

import static org.assertj.core.api.Assertions.assertThat;

import in.tdb.parking.common.util.FinancialYear;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class FinancialYearTest {

    @Test
    void of_eitherSideOfFirstApril_changesYear() {
        assertThat(FinancialYear.of(LocalDate.of(2027, 3, 31))).isEqualTo("2026-27");
        assertThat(FinancialYear.of(LocalDate.of(2027, 4, 1))).isEqualTo("2027-28");
    }

    @Test
    void of_centuryEnd_padsToTwoDigits() {
        assertThat(FinancialYear.of(LocalDate.of(2099, 4, 1))).isEqualTo("2099-00");
        assertThat(FinancialYear.of(LocalDate.of(2009, 3, 1))).isEqualTo("2008-09");
    }
}
