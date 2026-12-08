package com.example.ready2gobackend.dto;

import com.example.ready2gobackend.model.Ticket;
import com.example.ready2gobackend.model.enumerations.TicketLeg;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;


// What the drive sees after scanning a QR code
@Data
@Builder
public class TicketValidationResponse {
    private boolean valid;
    private String message;
    private TicketLeg leg;
    private Long ticketId;
    private Integer seatNumber;
    private String fromCity;
    private String toCity;
    private LocalDateTime departureTime;
}
