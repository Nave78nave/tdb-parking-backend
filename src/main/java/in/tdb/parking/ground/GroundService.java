package in.tdb.parking.ground;

import in.tdb.parking.common.error.BusinessException;
import in.tdb.parking.common.error.ErrorCode;
import in.tdb.parking.ground.dto.CreateGroundRequest;
import in.tdb.parking.ground.dto.GroundResponse;
import in.tdb.parking.ground.dto.UpdateGroundRequest;
import in.tdb.parking.window.WindowRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GroundService {

    private final GroundRepository grounds;
    private final WindowRepository windows;
    private final Clock clock;

    @Transactional
    public GroundResponse create(CreateGroundRequest request) {
        ParkingGround ground =
                new ParkingGround(
                        request.code(),
                        request.name().strip(),
                        request.baseCamp().strip(),
                        request.totalSpaces(),
                        request.defaultWindowMinutes(),
                        clock.instant());
        try {
            return GroundResponse.from(grounds.saveAndFlush(ground));
        } catch (DataIntegrityViolationException ex) {
            throw new BusinessException(
                    ErrorCode.GROUND_CODE_EXISTS,
                    "Ground code " + request.code() + " is already in use",
                    Map.of("code", request.code()));
        }
    }

    @Transactional(readOnly = true)
    public List<GroundResponse> list(GroundStatus status) {
        List<ParkingGround> found =
                status == null
                        ? grounds.findAllByOrderByCode()
                        : grounds.findByStatusOrderByCode(status);
        return found.stream().map(GroundResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public GroundResponse get(String code) {
        return GroundResponse.from(grounds.findByCode(code).orElseThrow(() -> notFound(code)));
    }

    @Transactional
    public GroundResponse update(String code, UpdateGroundRequest request) {
        ParkingGround ground = lock(code);
        if (request.totalSpaces() != null) {
            int largest = windows.largestCapacityFrom(ground.getId(), LocalDate.now(clock));
            if (request.totalSpaces() < largest) {
                throw new BusinessException(
                        ErrorCode.CAPACITY_EXCEEDS_GROUND,
                        "An upcoming window has a larger capacity",
                        Map.of("largestWindowCapacity", largest));
            }
        }
        ground.update(
                request.name(),
                request.baseCamp(),
                request.totalSpaces(),
                request.defaultWindowMinutes(),
                clock.instant());
        return GroundResponse.from(ground);
    }

    @Transactional
    public GroundResponse changeStatus(String code, GroundStatus status) {
        ParkingGround ground = lock(code);
        ground.changeStatus(status, clock.instant());
        return GroundResponse.from(ground);
    }

    /** Finds the ground and locks it until the current transaction ends. */
    @Transactional
    public ParkingGround lock(String code) {
        return grounds.findByCodeForUpdate(code).orElseThrow(() -> notFound(code));
    }

    private static BusinessException notFound(String code) {
        return new BusinessException(
                ErrorCode.GROUND_NOT_FOUND, "Parking ground not found", Map.of("code", code));
    }
}
