package in.tdb.parking.support;

import in.tdb.parking.config.ClockConfig;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/** A clock the tests move by hand. */
public class MutableClock extends Clock {

    private volatile Instant instant;

    public void set(String istDateTime) {
        instant = LocalDateTime.parse(istDateTime).atZone(ClockConfig.IST).toInstant();
    }

    @Override
    public Instant instant() {
        return instant;
    }

    @Override
    public ZoneId getZone() {
        return ClockConfig.IST;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return Clock.fixed(instant, zone);
    }
}
