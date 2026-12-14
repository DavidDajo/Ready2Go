package com.example.ready2gobackend.service;

import com.example.ready2gobackend.event.PaymentFailedEvent;
import com.example.ready2gobackend.event.StudentDocumentReviewedEvent;
import com.example.ready2gobackend.event.TicketAffectedByCancellationEvent;
import com.example.ready2gobackend.event.TicketPurchasedEvent;

// Turns domain events into emails to the user
public interface NotificationService {

    // Ticket with QR code + receipt
    void ticketPurchased(TicketPurchasedEvent event);

    void paymentFailed(PaymentFailedEvent event);

    // Trip cancelled by the company: full refund, or the return leg reopened
    void ticketAffectedByCancellation(TicketAffectedByCancellationEvent event);

    void studentDocumentReviewed(StudentDocumentReviewedEvent event);
}
