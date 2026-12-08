package com.example.ready2gobackend.dto;

import com.example.ready2gobackend.model.enumerations.ReservationStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class SeatReservationResponse {
    private Long id;
    private Long tripId;
    private Integer seatNumber;
    private ReservationStatus status;
    private LocalDateTime expiresAt;
    // For the checkout countdown on the frontend (0 once the hold is no longer active)
    private long secondsRemaining;
}
