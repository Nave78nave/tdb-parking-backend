package in.tdb.parking.idempotency.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import in.tdb.parking.common.RetryTransactionException;
import in.tdb.parking.exception.ApiException;
import in.tdb.parking.exception.ErrorCode;
import in.tdb.parking.idempotency.model.IdempotencyRecord;
import in.tdb.parking.idempotency.model.StoredResponse;
import in.tdb.parking.idempotency.repository.IdempotencyRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Runs a request at most once per key.
 *
 * <p>The key is inserted before the work, in the same transaction, so a simultaneous resend cannot
 * run it too. A rejection rolls that transaction back, so it is stored in a second one.
 *
 * <p>Deliberately not {@code @Transactional}: it starts and ends its own transactions.
 */
@Service
@RequiredArgsConstructor
public class IdempotencyService {

    private static final Pattern UUID_FORMAT =
            Pattern.compile("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");
    private static final Duration WAIT_FOR_FIRST_REQUEST = Duration.ofSeconds(5);
    private static final long PAUSE_MILLIS = 25;

    private final IdempotencyRepository records;
    private final TransactionTemplate transaction;
    private final ObjectMapper json;
    private final Clock clock;

    /**
     * @param details what the client asked for; a resend must match it
     * @param work does the request and returns its successful response
     * @param rejection renders a business rejection so that it can be stored
     */
    public StoredResponse execute(
            String rawKey,
            Object details,
            Supplier<StoredResponse> work,
            Function<ApiException, StoredResponse> rejection) {
        String key = validate(rawKey);
        String hash = hash(details);
        long deadline = System.nanoTime() + WAIT_FOR_FIRST_REQUEST.toNanos();
        do {
            Optional<IdempotencyRecord> existing = records.findById(key);
            if (existing.isPresent()) {
                return replay(existing.get(), hash);
            }
            try {
                return runOnce(key, hash, work);
            } catch (KeyTaken | RetryTransactionException lostRace) {
                pause();
            } catch (ApiException rejected) {
                StoredResponse response = rejection.apply(rejected);
                if (storeRejection(key, hash, response)) {
                    return response;
                }
            }
        } while (System.nanoTime() < deadline);
        throw new ApiException(
                ErrorCode.SERVICE_BUSY, "The request could not be completed in time, try again");
    }

    private StoredResponse runOnce(String key, String hash, Supplier<StoredResponse> work) {
        return transaction.execute(
                status -> {
                    IdempotencyRecord record = claim(key, hash);
                    StoredResponse response = work.get();
                    record.complete(response.status(), response.body(), response.bookingId());
                    return response;
                });
    }

    private boolean storeRejection(String key, String hash, StoredResponse response) {
        try {
            transaction.executeWithoutResult(
                    status -> claim(key, hash).complete(response.status(), response.body(), null));
            return true;
        } catch (KeyTaken taken) {
            // Another copy of this request finished first; its answer is the one to give.
            return false;
        }
    }

    private IdempotencyRecord claim(String key, String hash) {
        try {
            return records.saveAndFlush(new IdempotencyRecord(key, hash, clock.instant()));
        } catch (DataIntegrityViolationException | PessimisticLockingFailureException ex) {
            throw new KeyTaken();
        }
    }

    private StoredResponse replay(IdempotencyRecord record, String hash) {
        if (!record.matches(hash)) {
            throw new ApiException(
                    ErrorCode.IDEMPOTENCY_KEY_REUSED,
                    "This Idempotency-Key was already used for a different request");
        }
        return new StoredResponse(
                record.getResponseStatus(), record.getResponseBody(), record.getBookingId());
    }

    private static String validate(String rawKey) {
        if (rawKey == null || rawKey.isBlank()) {
            throw new ApiException(
                    ErrorCode.IDEMPOTENCY_KEY_REQUIRED, "Header 'Idempotency-Key' is required");
        }
        String key = rawKey.strip().toLowerCase(Locale.ROOT);
        if (!UUID_FORMAT.matcher(key).matches()) {
            throw new ApiException(ErrorCode.VALIDATION_FAILED, "Idempotency-Key must be a UUID");
        }
        return key;
    }

    private String hash(Object details) {
        try {
            byte[] bytes = json.writeValueAsString(details).getBytes(StandardCharsets.UTF_8);
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (JsonProcessingException | NoSuchAlgorithmException ex) {
            throw new IllegalStateException("Could not hash the request", ex);
        }
    }

    private static void pause() {
        try {
            Thread.sleep(PAUSE_MILLIS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ApiException(ErrorCode.SERVICE_BUSY, "Interrupted while waiting");
        }
    }

    private static final class KeyTaken extends RuntimeException {}
}
