package in.tdb.parking.receipt.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.io.Serializable;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** The last receipt number issued for one ground in one financial year. */
@Entity
@Table(name = "receipt_counter")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ReceiptCounter {

    @Embeddable
    public record Key(String groundCode, String financialYear) implements Serializable {}

    @EmbeddedId private Key key;

    @Column(name = "last_seq")
    private int lastSequence;
}
