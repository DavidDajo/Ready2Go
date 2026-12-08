package com.example.ready2gobackend.dto;

import com.example.ready2gobackend.model.enumerations.PaymentStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class PaymentResponse {
    private Long id;
    private Long ticketId;
    private BigDecimal amount;
    private PaymentStatus status;
    private String receiptNumber;
    private String cardLast4;
    private String failureReason;
    private LocalDateTime createdAt;
    private LocalDateTime refundedAt;
}
