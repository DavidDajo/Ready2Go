package com.example.ready2gobackend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class TripCancelRequest {

    // Shown to the passengers in the notification email
    @NotBlank
    @Size(max = 255)
    private String reason;
}
