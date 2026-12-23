package in.tdb.parking.booking.service;

import in.tdb.parking.booking.model.ActiveHold;
import in.tdb.parking.booking.model.ActiveHold.KeyType;
import in.tdb.parking.booking.model.Booking;
import in.tdb.parking.booking.repository.ActiveHoldRepository;
import in.tdb.parking.exception.ApiException;
import in.tdb.parking.exception.ErrorCode;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Enforces one active booking per phone and per vehicle through a unique key. */
@Service
@RequiredArgsConstructor
public class ActiveHoldService {

    private final ActiveHoldRepository holds;
    private final Clock clock;

    @Value("${parking.one-active-booking.enabled:false}")
    private boolean enabled;

    /** Frees the phone and vehicles for a new booking. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void release(UUID bookingId) {
        holds.deleteByBooking(bookingId);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void claim(Booking booking) {
        if (!enabled) {
            return;
        }
        Instant now = clock.instant();
        holds.deleteExpired(KeyType.PHONE, List.of(booking.getPhone()), now);
        holds.deleteExpired(KeyType.VEHICLE, booking.getVehicles(), now);

        Instant expiresAt = booking.getWindow().endsAt().atZone(clock.getZone()).toInstant();
        List<ActiveHold> claimed = new ArrayList<>();
        claimed.add(new ActiveHold(KeyType.PHONE, booking.getPhone(), booking.getId(), expiresAt));
        booking.getVehicles()
                .forEach(
                        vehicle ->
                                claimed.add(
                                        new ActiveHold(
                                                KeyType.VEHICLE,
                                                vehicle,
                                                booking.getId(),
                                                expiresAt)));
        try {
            holds.saveAllAndFlush(claimed);
        } catch (DataIntegrityViolationException ex) {
            throw new ApiException(
                    ErrorCode.ACTIVE_BOOKING_EXISTS,
                    "This phone or vehicle already has an active booking");
        }
    }
}
