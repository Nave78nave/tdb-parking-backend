package in.tdb.parking.idempotency.repository;

import in.tdb.parking.idempotency.model.IdempotencyRecord;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IdempotencyRepository extends JpaRepository<IdempotencyRecord, String> {}
