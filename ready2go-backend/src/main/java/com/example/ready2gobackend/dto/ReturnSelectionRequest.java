package com.example.ready2gobackend.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ReturnSelectionRequest {

    @NotNull
    private Long returnTripId;
}
