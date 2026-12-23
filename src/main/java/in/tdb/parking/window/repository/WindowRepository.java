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

    /**
     * Sells the spaces only if they are still free. The database checks and writes in one step, so
     * this holds across threads and application instances. Returns 0 when there is not enough room.
     */
    @Modifying
    @Query(
            """
            update ParkingWindow w set w.sold = w.sold + :spaces
            where w.id = :id and w.sold + :spaces <= w.capacity
            """)
    int reserve(UUID id, int spaces);

    /** Read from the database, not from an already loaded entity. */
    @Query("select w.capacity - w.sold from ParkingWindow w where w.id = :id")
    int remaining(UUID id);

    @Modifying
    @Query("update ParkingWindow w set w.sold = w.sold - :spaces where w.id = :id")
    void release(UUID id, int spaces);
}
