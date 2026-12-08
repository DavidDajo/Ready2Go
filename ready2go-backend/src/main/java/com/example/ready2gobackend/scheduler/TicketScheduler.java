package com.example.ready2gobackend.scheduler;

import com.example.ready2gobackend.service.TicketService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class TicketScheduler {
    private final TicketService ticketService;

    //Hourly: open return tickets past their 30 days become EXPIRED

    @Scheduled(fixedDelay = 3_600_000)
    public void expireOpenTickets() {
        int expired = ticketService.expireOpenTickets();
        if (expired > 0) {
            log.info("Expired {} open return tickets", expired);
        }
    }
}
