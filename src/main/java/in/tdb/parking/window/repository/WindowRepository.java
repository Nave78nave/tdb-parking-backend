package in.tdb.parking.window.repository;

import in.tdb.parking.window.model.ParkingWindow;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface WindowRepository extends JpaRepository<ParkingWindow, UUID> {

    @Query(
            """
            select count(w) > 0 from ParkingWindow w
            where w.ground.id = :groundId and w.windowDate = :date
              and w.startTime < :end and w.endTime > :start
            """)
    boolean overlaps(UUID groundId, LocalDate date, LocalTime start, LocalTime end);

    /** Largest capacity among windows on or after the given date, or 0 if there are none. */
    @Query(
            """
            select coalesce(max(w.capacity), 0) from ParkingWindow w
            where w.ground.id = :groundId and w.windowDate >= :from
            """)
    int largestCapacityFrom(UUID groundId, LocalDate from);

    // Each sale or release is one statement, so the database checks and writes together. This holds
    // across threads and application instances. A sale returns 0 when there is not enough room.

    /** General sale while unsold tatkal spaces are held back. */
    @Modifying
    @Query(
            """
            update ParkingWindow w set w.sold = w.sold + :spaces
            where w.id = :id and w.sold + w.tatkalAvailable + :spaces <= w.capacity
            """)
    int reserveOutsidePool(UUID id, int spaces);

    /** General sale once unsold tatkal spaces are open to everyone. */
    @Modifying
    @Query(
            """
            update ParkingWindow w set w.sold = w.sold + :spaces
            where w.id = :id and w.sold + w.tatkalSold + :spaces <= w.capacity
            """)
    int reserveAnyUnsold(UUID id, int spaces);

    @Modifying
    @Query(
            """
            update ParkingWindow w set w.tatkalSold = w.tatkalSold + 1
            where w.id = :id and w.tatkalSold < w.tatkalAvailable
              and w.sold + w.tatkalSold < w.capacity
            """)
    int reserveTatkal(UUID id);

    @Modifying
    @Query("update ParkingWindow w set w.sold = w.sold - :spaces where w.id = :id")
    void release(UUID id, int spaces);

    @Modifying
    @Query(
            """
            update ParkingWindow w
            set w.sold = w.sold - :spaces, w.tatkalAvailable = w.tatkalAvailable + :spaces
            where w.id = :id
            """)
    void releaseToPool(UUID id, int spaces);

    @Modifying
    @Query("update ParkingWindow w set w.tatkalSold = w.tatkalSold - 1 where w.id = :id")
    void releaseTatkal(UUID id);
}
