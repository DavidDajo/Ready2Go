package com.example.ready2gobackend.dto;

import com.example.ready2gobackend.model.enumerations.TicketType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class PurchaseRequest {

    //The 5-minute seat hold created when the user selected the trip
    @NotNull
    private Long reservationId;

    @NotNull
    private TicketType ticketType;

    // Token from the card provider (never a raw card number
    @NotBlank
    private String paymentToken;
}
