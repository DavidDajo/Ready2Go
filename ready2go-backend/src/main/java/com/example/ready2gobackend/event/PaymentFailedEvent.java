package com.example.ready2gobackend.event;

// Published when a payment fails or is reversed -> a listener will email the failure notice
public record PaymentFailedEvent(Long paymentId, Long userId, String reason) {
}