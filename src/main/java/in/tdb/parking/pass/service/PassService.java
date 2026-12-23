package in.tdb.parking.pass.service;

import in.tdb.parking.booking.contract.BookingResponse;
import in.tdb.parking.booking.model.BookingStatus;
import in.tdb.parking.booking.service.BookingService;
import in.tdb.parking.exception.ApiException;
import in.tdb.parking.exception.ErrorCode;
import in.tdb.parking.pass.contract.PassResponse;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * One pass per vehicle. Passes are worked out from the booking each time, so nothing extra is
 * stored.
 */
@Service
@RequiredArgsConstructor
public class PassService {

    private final BookingService bookings;
    private final QrSigner signer;
    private final QrImageService images;

    public List<PassResponse> passes(UUID bookingId) {
        BookingResponse booking = bookings.get(bookingId);
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new ApiException(ErrorCode.PASS_CANCELLED, "This booking is cancelled");
        }
        if (booking.getReceiptNo() == null) {
            throw new ApiException(
                    ErrorCode.PASS_NOT_AVAILABLE, "This booking has no receipt number");
        }
        return IntStream.range(0, booking.getVehicles().size())
                .mapToObj(index -> pass(booking, index))
                .toList();
    }

    /** Passes are numbered from 1, in the order the vehicles were booked. */
    public byte[] image(UUID bookingId, int number) {
        List<PassResponse> passes = passes(bookingId);
        if (number < 1 || number > passes.size()) {
            throw new ApiException(ErrorCode.NOT_FOUND, "No such pass");
        }
        return images.png(passes.get(number - 1).getQrText());
    }

    /** Name and phone are left out: QR codes get photographed and shared. */
    private PassResponse pass(BookingResponse booking, int index) {
        String passNumber = booking.getReceiptNo() + "-" + (index + 1);
        String vehicle = booking.getVehicles().get(index);
        String payload =
                String.join(
                        "|",
                        passNumber,
                        booking.getDate().toString(),
                        booking.getStartTime().toString(),
                        booking.getEndTime().toString(),
                        vehicle);
        return new PassResponse(
                passNumber,
                vehicle,
                signer.sign(payload),
                "/api/bookings/%s/passes/%d/qr.png".formatted(booking.getId(), index + 1));
    }
}
