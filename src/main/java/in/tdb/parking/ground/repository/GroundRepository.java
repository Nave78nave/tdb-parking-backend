package in.tdb.parking.ground.repository;

import in.tdb.parking.ground.model.GroundStatus;
import in.tdb.parking.ground.model.ParkingGround;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface GroundRepository extends JpaRepository<ParkingGround, UUID> {

    Optional<ParkingGround> findByCode(String code);

    /** Locks the ground so that changes to its set of windows happen one at a time. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select g from ParkingGround g where g.code = :code")
    Optional<ParkingGround> findByCodeForUpdate(String code);

    List<ParkingGround> findAllByOrderByCode();

    List<ParkingGround> findByStatusOrderByCode(GroundStatus status);
}
