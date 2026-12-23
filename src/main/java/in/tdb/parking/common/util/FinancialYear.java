package in.tdb.parking.common.util;

import java.time.LocalDate;
import java.time.Month;

/** The April to March year, written like 2026-27. */
public final class FinancialYear {

    private FinancialYear() {}

    public static String of(LocalDate date) {
        int start =
                date.getMonthValue() >= Month.APRIL.getValue()
                        ? date.getYear()
                        : date.getYear() - 1;
        return "%d-%02d".formatted(start, (start + 1) % 100);
    }
}
