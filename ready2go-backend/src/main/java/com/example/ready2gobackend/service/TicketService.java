package com.example.ready2gobackend.service;

import com.example.ready2gobackend.dto.*;
import com.example.ready2gobackend.model.enumerations.TicketType;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface TicketService {

    //Final step before payment: price with the student discount applied if eligible
    PriceQuoteResponse getQuote(Long userId, Long reservationId, TicketType ticketType);

    //Charge the card, create the ticket, confirm the seat, record the payment
    PurchaseResponse purchaseTicket(Long userId, PurchaseRequest request);

    //"My tickets"
    List<TicketResponse> getUserTickets(Long userId);

    TicketResponse getTicket(Long ticketId, Long userId);

    // Open return ticket: the return trips this ticket can still use on that day
    // (same company, reverse route, after the outbound arrives and before the ticket expires)
    List<TripResponse> getReturnOptions(Long ticketId, Long userId, LocalDate date, LocalTime fromTime);

    //Open return ticket: user picks the return date/time from the available trips
    TicketResponse selectReturnTrip(Long ticketId, Long userId, Long returnTripId);

    // Driver scans the QR code: validates the ticket and marks the matching leg as used
    TicketValidationResponse scanTicket(String qrToken);

    //Scheduled job: open return tickets older than 30 days become EXPIRED
    int expireOpenTickets();
}
