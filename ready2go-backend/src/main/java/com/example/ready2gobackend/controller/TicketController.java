package com.example.ready2gobackend.controller;

import com.example.ready2gobackend.dto.*;
import com.example.ready2gobackend.model.enumerations.TicketType;
import com.example.ready2gobackend.security.CurrentUserId;
import com.example.ready2gobackend.service.PaymentService;
import com.example.ready2gobackend.service.TicketService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping("/api/tickets")
@RequiredArgsConstructor
public class
TicketController {

    private final TicketService ticketService;
    private final PaymentService paymentService;

    //Last step before paying: price with the 30% student discount if the user is eligible
    //GET /api/tickets/quote?reservationId=1&ticketType=ONE_WAY
    @GetMapping("/quote")
    public PriceQuoteResponse quote(@CurrentUserId Long userId,
                                    @RequestParam("reservationId") Long reservationId,
                                    @RequestParam("ticketType")TicketType ticketType) {
        return ticketService.getQuote(userId, reservationId, ticketType);
    }

    //200 when the payment went through, 402 when the card was declined (body still explains why)
    @PostMapping("/purchase")
    public ResponseEntity<PurchaseResponse> purchase(@CurrentUserId Long userId,
                                                     @Valid @RequestBody PurchaseRequest request) {
        PurchaseResponse response = ticketService.purchaseTicket(userId, request);
        HttpStatus status = response.isSuccess() ? HttpStatus.OK : HttpStatus.PAYMENT_REQUIRED;
        return ResponseEntity.status(status).body(response);
    }

    // "My tickets"
    @GetMapping
    public List<TicketResponse> myTickets(@CurrentUserId Long userId) {
        return ticketService.getUserTickets(userId);
    }

    @GetMapping("/{id}")
    public TicketResponse getTicket(@CurrentUserId Long userId, @PathVariable("id") Long id) {
        return ticketService.getTicket(id, userId);
    }

    // Receipt of this ticket
    @GetMapping("/{id}/payment")
    public PaymentResponse getPayment(@CurrentUserId Long userId, @PathVariable("id") Long id) {
        return paymentService.getPaymentByTicket(id, userId);
    }

    //Open return ticket: the trips the passenger can still choose from
    // GET /api/tickets/5/return-options?date=2026-12-12&time=08:00   (time is optional)
    @GetMapping("/{id}/return-options")
    public List<TripResponse> returnOptions(@CurrentUserId Long userId,
                                            @PathVariable("id") Long id,
                                            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                            @RequestParam(value = "time", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime time) {
        return ticketService.getReturnOptions(id, userId, date, time);
    }

    //Open return ticket: the passenger picks the return trip
    @PostMapping("/{id}/return")
    public TicketResponse selectReturnTrip(@CurrentUserId Long userId,
                                           @PathVariable("id") Long id,
                                           @Valid @RequestBody ReturnSelectionRequest request) {
        return ticketService.selectReturnTrip(id, userId, request.getReturnTripId());
    }

}
