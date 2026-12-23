package in.tdb.parking.booking.repository;

import in.tdb.parking.booking.model.ActiveHold;
import java.time.Instant;
import java.util.Collection;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface ActiveHoldRepository extends JpaRepository<ActiveHold, UUID> {

    @Modifying
    @Query(
            """
            delete from ActiveHold h
            where h.keyType = :type and h.keyValue in :values and h.expiresAt <= :now
            """)
    void deleteExpired(ActiveHold.KeyType type, Collection<String> values, Instant now);

    @Modifying
    @Query("delete from ActiveHold h where h.bookingId = :bookingId")
    void deleteByBooking(UUID bookingId);
}
