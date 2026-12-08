package com.example.ready2gobackend.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

//What the driver's app sends after reading a QR code
@Data
public class ScanRequest {

    @NotBlank
    private String qrToken;
}
