package com.example.ready2gobackend.payment;


// Abstraction over the card provider. MockPaymentGateway is used for now;
// a StripePaymentGateway can implement the same interface later without touching the services.

import java.math.BigDecimal;

// IMPORTANT: the backend never receives raw card numbers. The frontend sends the card to the
// provider (Stripe.js or similar) and passes us only a token
public interface PaymentGateway {
    ChargeResult charge(String paymentToken, BigDecimal amount, String description);

    void refund(String providerTxnId);
}
