package in.tdb.parking.ground.service;

import java.time.LocalDate;
import java.util.UUID;

/**
 * What a ground needs to know about its windows. Implemented by the window feature, so that this
 * package does not depend on it.
 */
public interface UpcomingWindows {

    /** Largest capacity among windows on or after the date, or 0 if there are none. */
    int largestCapacityFrom(UUID groundId, LocalDate from);
}
