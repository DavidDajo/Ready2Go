package com.example.ready2gobackend.controller;

import com.example.ready2gobackend.dto.ScanRequest;
import com.example.ready2gobackend.dto.TicketValidationResponse;
import com.example.ready2gobackend.security.AccessGuard;
import com.example.ready2gobackend.security.CurrentUserId;
import com.example.ready2gobackend.service.TicketService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/driver")
@RequiredArgsConstructor
public class DriverController {

    private final TicketService ticketService;
    private final AccessGuard accessGuard;

    //The driver scans the QR code. Always answers 200: read "valid" and "message" in the body.
    // A valid scan marks that leg of the ticket as used, so scanning twice is rejected.
    @PostMapping("/scan")
    public TicketValidationResponse scan(@CurrentUserId Long userId, @Valid @RequestBody ScanRequest request) {
        accessGuard.requireDriverOrAdmin(userId);
        return ticketService.scanTicket(request.getQrToken());
    }
}
