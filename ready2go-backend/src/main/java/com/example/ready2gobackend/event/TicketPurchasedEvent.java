package com.example.ready2gobackend.event;

// Published after a successful purchase -> a listener will email the ticket (QR) and the receipt
public record TicketPurchasedEvent(Long ticketId, Long paymentId) {

}
