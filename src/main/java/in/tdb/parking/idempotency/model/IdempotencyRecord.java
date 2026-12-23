package in.tdb.parking.idempotency.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Persistable;

/** The outcome of one booking request, kept so that a resend gets the same answer. */
@Entity
@Table(name = "idempotency_record")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class IdempotencyRecord implements Persistable<String> {

    @Id
    @Column(name = "idem_key")
    private String key;

    private String requestHash;
    private Integer responseStatus;

    @Column(columnDefinition = "clob")
    @Lob
    private String responseBody;

    private UUID bookingId;
    private Instant createdAt;

    /** Makes saving always insert, so a taken key fails instead of being overwritten. */
    @Transient private boolean stored;

    public IdempotencyRecord(String key, String requestHash, Instant now) {
        this.key = key;
        this.requestHash = requestHash;
        this.createdAt = now;
    }

    public void complete(int status, String body, UUID booking) {
        this.responseStatus = status;
        this.responseBody = body;
        this.bookingId = booking;
    }

    public boolean matches(String hash) {
        return requestHash.equals(hash);
    }

    @Override
    public String getId() {
        return key;
    }

    @Override
    public boolean isNew() {
        return !stored;
    }

    @PostPersist
    @PostLoad
    void markStored() {
        stored = true;
    }
}
