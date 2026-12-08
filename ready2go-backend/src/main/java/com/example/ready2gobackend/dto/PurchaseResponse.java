package com.example.ready2gobackend.dto;

import lombok.Builder;
import lombok.Data;


// A failed payment is a normal outcome (not an exception), so the screen can show the reason
@Data
@Builder
public class PurchaseResponse {
    private boolean success;
    private String message;
    private TicketResponse ticket; //null when the purchase failed
    private PaymentResponse payment;
}
