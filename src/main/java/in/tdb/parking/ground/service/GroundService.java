package in.tdb.parking.ground.service;

import in.tdb.parking.exception.ApiException;
import in.tdb.parking.exception.ErrorCode;
import in.tdb.parking.ground.contract.CreateGroundRequest;
import in.tdb.parking.ground.contract.GroundResponse;
import in.tdb.parking.ground.contract.UpdateGroundRequest;
import in.tdb.parking.ground.model.GroundStatus;
import in.tdb.parking.ground.model.ParkingGround;
import in.tdb.parking.ground.repository.GroundRepository;
import in.tdb.parking.window.repository.WindowRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GroundService {

    private final GroundRepository grounds;
    private final WindowRepository windows;
    private final Clock clock;
    private final ModelMapper mapper;

    @Transactional
    public GroundResponse create(CreateGroundRequest request) {
        ParkingGround ground =
                new ParkingGround(
                        request.getCode(),
                        request.getName().strip(),
                        request.getBaseCamp().strip(),
                        request.getTotalSpaces(),
                        request.getDefaultWindowMinutes(),
                        clock.instant());
        try {
            return toResponse(grounds.saveAndFlush(ground));
        } catch (DataIntegrityViolationException ex) {
            throw new ApiException(
                    ErrorCode.GROUND_CODE_EXISTS,
                    "Ground code " + request.getCode() + " is already in use",
                    Map.of("code", request.getCode()));
        }
    }

    @Transactional(readOnly = true)
    public List<GroundResponse> list(GroundStatus status) {
        List<ParkingGround> found =
                status == null
                        ? grounds.findAllByOrderByCode()
                        : grounds.findByStatusOrderByCode(status);
        return found.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public GroundResponse get(String code) {
        return toResponse(grounds.findByCode(code).orElseThrow(() -> notFound(code)));
    }

    @Transactional
    public GroundResponse update(String code, UpdateGroundRequest request) {
        ParkingGround ground = lock(code);
        if (request.getTotalSpaces() != null) {
            int largest = windows.largestCapacityFrom(ground.getId(), LocalDate.now(clock));
            if (request.getTotalSpaces() < largest) {
                throw new ApiException(
                        ErrorCode.CAPACITY_EXCEEDS_GROUND,
                        "An upcoming window has a larger capacity",
                        Map.of("largestWindowCapacity", largest));
            }
        }
        ground.update(
                request.getName(),
                request.getBaseCamp(),
                request.getTotalSpaces(),
                request.getDefaultWindowMinutes(),
                clock.instant());
        return toResponse(ground);
    }

    @Transactional
    public GroundResponse changeStatus(String code, GroundStatus status) {
        ParkingGround ground = lock(code);
        ground.changeStatus(status, clock.instant());
        return toResponse(ground);
    }

    /** Finds the ground and locks it until the current transaction ends. */
    @Transactional
    public ParkingGround lock(String code) {
        return grounds.findByCodeForUpdate(code).orElseThrow(() -> notFound(code));
    }

    private GroundResponse toResponse(ParkingGround ground) {
        return mapper.map(ground, GroundResponse.class);
    }

    private static ApiException notFound(String code) {
        return new ApiException(
                ErrorCode.GROUND_NOT_FOUND, "Parking ground not found", Map.of("code", code));
    }
}
