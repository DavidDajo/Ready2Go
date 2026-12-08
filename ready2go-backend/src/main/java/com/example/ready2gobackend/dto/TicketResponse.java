package com.example.ready2gobackend.dto;

import com.example.ready2gobackend.model.enumerations.TicketStatus;
import com.example.ready2gobackend.model.enumerations.TicketType;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class TicketResponse {
    private Long id;
    private String qrToken;
    private TicketType ticketType;
    private TicketStatus status;

    private String fromCity;
    private String toCity;
    private String companyName;
    private LocalDateTime departureTime;
    private LocalDateTime arrivalTime;
    private Integer seatNumber;
    private boolean outboundUsed;

    // Return leg (empty while an open return has no slot yet)
    private Long returnTripId;
    private LocalDateTime returnDepartureTime;
    private LocalDateTime returnArrivalTime;
    private Integer returnSeatNumber;
    private boolean returnUsed;

    private BigDecimal originalPrice;
    private int discountPercent;
    private BigDecimal finalPrice;

    private LocalDateTime expiresAt;
    private LocalDateTime purchaseDate;
}
