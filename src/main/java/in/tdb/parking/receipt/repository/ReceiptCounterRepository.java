package in.tdb.parking.receipt.repository;

import in.tdb.parking.receipt.model.ReceiptCounter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface ReceiptCounterRepository
        extends JpaRepository<ReceiptCounter, ReceiptCounter.Key> {

    /** Also locks the row until the transaction ends. Returns 0 if there is no row yet. */
    @Modifying
    @Query(
            """
            update ReceiptCounter c set c.lastSequence = c.lastSequence + 1
            where c.key.groundCode = :groundCode and c.key.financialYear = :financialYear
            """)
    int increment(String groundCode, String financialYear);

    @Query(
            """
            select c.lastSequence from ReceiptCounter c
            where c.key.groundCode = :groundCode and c.key.financialYear = :financialYear
            """)
    int lastSequence(String groundCode, String financialYear);

    @Modifying
    @Query(
            value =
                    """
                    insert into receipt_counter (ground_code, financial_year, last_seq)
                    values (:groundCode, :financialYear, 1)
                    """,
            nativeQuery = true)
    void start(String groundCode, String financialYear);
}
