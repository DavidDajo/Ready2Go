package com.example.ready2gobackend.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class TripRequest {

    @NotNull
    private Long routeId;

    @NotNull
    private Long companyId;

    @NotNull
    private LocalDateTime departureTime;

    @NotNull
    private LocalDateTime arrivalTime;

    @NotNull
    @Min(1)
    private Integer totalSeats;

    @NotNull
    @DecimalMin("0.01")
    private BigDecimal price;

    //Price of a return ticket when this trip is the outbound leg (optional)
    @DecimalMin("0.01")
    private BigDecimal returnPrice;
}
