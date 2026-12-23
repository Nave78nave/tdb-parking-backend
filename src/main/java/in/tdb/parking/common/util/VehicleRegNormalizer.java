package in.tdb.parking.common.util;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/** Turns "kl 01-ab 1234" into "KL01AB1234" so one vehicle always reads the same. */
public final class VehicleRegNormalizer {

    private static final Pattern STATE_SERIES = Pattern.compile("[A-Z]{2}\\d{1,2}[A-Z]{0,3}\\d{4}");
    private static final Pattern BHARAT_SERIES = Pattern.compile("\\d{2}BH\\d{4}[A-Z]{1,2}");

    private VehicleRegNormalizer() {}

    /** Empty when the value is not an Indian registration number. */
    public static Optional<String> normalize(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        String value = raw.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
        boolean valid =
                STATE_SERIES.matcher(value).matches() || BHARAT_SERIES.matcher(value).matches();
        return valid ? Optional.of(value) : Optional.empty();
    }
}
