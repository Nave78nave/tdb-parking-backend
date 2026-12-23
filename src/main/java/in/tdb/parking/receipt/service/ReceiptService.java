package in.tdb.parking.receipt.service;

import in.tdb.parking.common.RetryTransactionException;
import in.tdb.parking.common.util.FinancialYear;
import in.tdb.parking.receipt.repository.ReceiptCounterRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Issues receipt numbers without gaps or duplicates. The counter changes in the booking's own
 * transaction: a booking that rolls back gives its number back, which a database sequence would
 * not. The counter row stays locked until commit, so bookings on one ground take turns.
 */
@Service
@RequiredArgsConstructor
public class ReceiptService {

    private final ReceiptCounterRepository counters;
    private final Clock clock;

    /** The financial year is that of the booking time in IST, not of the parking date. */
    @Transactional(propagation = Propagation.MANDATORY)
    public String next(String groundCode, Instant bookedAt) {
        String year = FinancialYear.of(LocalDate.ofInstant(bookedAt, clock.getZone()));
        int sequence = 1;
        if (counters.increment(groundCode, year) == 1) {
            sequence = counters.lastSequence(groundCode, year);
        } else {
            startCounter(groundCode, year);
        }
        return "%s/%s/%06d".formatted(groundCode, year, sequence);
    }

    private void startCounter(String groundCode, String year) {
        try {
            counters.start(groundCode, year);
        } catch (DataIntegrityViolationException | PessimisticLockingFailureException ex) {
            // Another first booking of the year is creating the row.
            throw new RetryTransactionException();
        }
    }
}
