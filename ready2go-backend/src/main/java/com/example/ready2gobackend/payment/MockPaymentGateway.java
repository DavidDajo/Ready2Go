package com.example.ready2gobackend.payment;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

//Fake card provider for development and demos. Behaves like Stripe's test tokens:
// tok_visa, tok_mastercard ---> success
// tok_declined ----> "Your card was declined"
// tok_insufficient_funds ---> "Your card has expired"
// anything else ----> "Invalid card"
@Component
@Slf4j
public class MockPaymentGateway implements PaymentGateway {

    @Override
    public ChargeResult charge(String paymentToken, BigDecimal amount, String description) {
        String txnId = "mock_" + UUID.randomUUID().toString().replace("-", "");
        String token = paymentToken == null ? "" : paymentToken.trim();

        ChargeResult result = switch (token) {
            case "tok_visa" -> success(txnId, "4242");
            case "tok_mastercard" -> success(txnId, "5555");
            case "tok_declined" -> failure("Your card was declined");
            case "tok_insufficient_funds" -> failure("Insufficient funds");
            case "tok_expired" -> failure("Your card has expired");
            default -> failure("Invalid card");
        };

        log.info("[MOCK GATEWAY] charge {} for '{}' -> {}", amount, description, result.isSuccess() ? "SUCCESS" + txnId : "FAILED (" + result.getFailureReason() + ")");
        return result;
    }

    @Override
    public void refund(String providerTxnId) {
        log.info("[MOCK GATEWAY] refund of {}", providerTxnId);
    }

    private static ChargeResult success(String txnId, String last4) {
        return ChargeResult.builder().success(true).providerTxnId(txnId).cardLast4(last4).build();
    }

    private static ChargeResult failure(String reason) {
        return ChargeResult.builder().success(false).failureReason(reason).build();
    }
}
