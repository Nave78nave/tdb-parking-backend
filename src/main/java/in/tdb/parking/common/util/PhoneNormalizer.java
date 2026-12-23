package in.tdb.parking.common.util;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Indian mobile numbers, stored as +91XXXXXXXXXX. */
public final class PhoneNormalizer {

    private static final Pattern MOBILE = Pattern.compile("(?:\\+91|0)?([6-9]\\d{9})");

    private PhoneNormalizer() {}

    /** Empty when the value is not an Indian mobile number. */
    public static Optional<String> normalize(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        Matcher matcher = MOBILE.matcher(raw.replaceAll("[\\s-]", ""));
        return matcher.matches() ? Optional.of("+91" + matcher.group(1)) : Optional.empty();
    }
}
