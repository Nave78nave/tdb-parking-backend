package in.tdb.parking.booking.repository;

import in.tdb.parking.booking.model.Booking;
import in.tdb.parking.booking.model.BookingStatus;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface BookingRepository extends JpaRepository<Booking, UUID> {

    /**
     * Cancels only a confirmed booking, so of several simultaneous calls exactly one gets 1 and
     * releases the spaces.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(
            """
            update Booking b set b.status = :cancelled, b.cancelledAt = :now
            where b.id = :id and b.status = :confirmed
            """)
    int cancel(UUID id, Instant now, BookingStatus confirmed, BookingStatus cancelled);
}
