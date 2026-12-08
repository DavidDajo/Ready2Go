package com.example.ready2gobackend.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class BusRouteRequest {
    @NotBlank
    private String fromCity;

    @NotBlank
    private String toCity;
}
