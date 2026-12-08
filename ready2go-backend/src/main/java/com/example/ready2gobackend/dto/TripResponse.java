package com.example.ready2gobackend.dto;


import com.example.ready2gobackend.model.enumerations.TripStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class TripResponse {
    private Long id;
    private Long routeId;
    private String fromCity;
    private String toCity;
    private Long companyId;
    private String companyName;
    private LocalDateTime departureTime;
    private LocalDateTime arrivalTime;
    private long travelMinutes;
    private Integer totalSeats;
    private Integer availableSeats;
    private BigDecimal price;
    private BigDecimal returnPrice;
    private TripStatus status;
}
