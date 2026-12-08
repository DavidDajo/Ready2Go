package com.example.ready2gobackend.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class BusRouteResponse {
    private Long id;
    private String fromCity;
    private String toCity;
}


