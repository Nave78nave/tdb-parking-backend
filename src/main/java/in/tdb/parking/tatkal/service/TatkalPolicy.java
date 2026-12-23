package in.tdb.parking.tatkal.service;

import in.tdb.parking.window.model.ParkingWindow;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * When tatkal applies to a window. Spaces cancelled close to the start are held for tatkal buyers;
 * whatever is still unsold shortly before the start goes back to everyone. Both moments are worked
 * out when asked, so no scheduled job is needed.
 */
@Component
public class TatkalPolicy {

    private final Clock clock;
    private final Duration releaseWindow;
    private final Duration fallbackBeforeStart;

    public TatkalPolicy(
            Clock clock,
            @Value("${tatkal.release-window:24h}") Duration releaseWindow,
            @Value("${tatkal.fallback-before-start:2h}") Duration fallbackBeforeStart) {
        this.clock = clock;
        this.releaseWindow = releaseWindow;
        this.fallbackBeforeStart = fallbackBeforeStart;
    }

    public LocalDateTime opensAt(ParkingWindow window) {
        return window.startsAt().minus(releaseWindow);
    }

    public boolean isOpen(ParkingWindow window) {
        LocalDateTime now = LocalDateTime.now(clock);
        return window.isTatkalEnabled()
                && !now.isBefore(opensAt(window))
                && !window.hasStarted(now);
    }

    /** True while unsold tatkal spaces are closed to general booking. */
    public boolean holdsBackPool(ParkingWindow window) {
        return LocalDateTime.now(clock).isBefore(window.startsAt().minus(fallbackBeforeStart));
    }

    /** True if a general booking cancelled now should feed the tatkal pool. */
    public boolean sendsCancellationsToPool(ParkingWindow window) {
        return isOpen(window) && holdsBackPool(window);
    }

    public int generalRemaining(ParkingWindow window) {
        int reserved = holdsBackPool(window) ? window.getTatkalAvailable() : window.getTatkalSold();
        return Math.max(0, window.getCapacity() - window.getSold() - reserved);
    }

    public int tatkalRemaining(ParkingWindow window) {
        int inPool = window.getTatkalAvailable() - window.getTatkalSold();
        int unsold = window.getCapacity() - window.getSold() - window.getTatkalSold();
        return Math.max(0, Math.min(inPool, unsold));
    }
}
