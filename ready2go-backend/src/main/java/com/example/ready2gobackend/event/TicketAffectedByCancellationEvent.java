package com.example.ready2gobackend.event;

import com.example.ready2gobackend.model.enumerations.CancellationOutcome;

import java.math.BigDecimal;

// Published once per affected ticket -> a listener will email the passenger.
// refundedAmount is zero for RETURN_REOPENED.
public record TicketAffectedByCancellationEvent(Long ticketId, CancellationOutcome outcome, BigDecimal refundedAmount, String reason) {

}
