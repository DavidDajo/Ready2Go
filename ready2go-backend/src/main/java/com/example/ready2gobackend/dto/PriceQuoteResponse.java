package com.example.ready2gobackend.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

// Shown on the final step before payment
@Data
@Builder
public class PriceQuoteResponse {
    private BigDecimal originalPrice;
    private int discountPercent;
    private BigDecimal finalPrice;
}

