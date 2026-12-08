package com.example.ready2gobackend.scheduler;

import com.example.ready2gobackend.service.SeatReservationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class ReservationScheduler {

    private final SeatReservationService seatReservationService;

    //Runs every minute: frees seats of checkouts abandoned for more than 5 minutes
    @Scheduled(fixedDelay = 60_000)
    public void releaseExpiredHolds() {
        int released = seatReservationService.releaseExpiredHolds();
        if(released > 0) {
            log.info("Released {} expired seat holds", released);
        }
    }
}
