package in.tdb.parking.window.service;

import in.tdb.parking.ground.service.UpcomingWindows;
import in.tdb.parking.window.repository.WindowRepository;
import java.time.LocalDate;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class UpcomingWindowsQuery implements UpcomingWindows {

    private final WindowRepository windows;

    @Override
    public int largestCapacityFrom(UUID groundId, LocalDate from) {
        return windows.largestCapacityFrom(groundId, from);
    }
}
