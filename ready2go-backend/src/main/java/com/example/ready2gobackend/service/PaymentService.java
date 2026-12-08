package com.example.ready2gobackend.service;

import com.example.ready2gobackend.dto.PaymentResponse;
import com.example.ready2gobackend.payment.ChargeResult;
import com.example.ready2gobackend.payment.PaymentGateway;

import java.math.BigDecimal;
import java.util.List;

public interface PaymentService {

    //Talks to the card provider. Does not touch the database;
    ChargeResult charge(String paymentToken, BigDecimal amount, String description);

    //Payment history rows (receipts for success, failure reasons for failures)
    PaymentResponse recordSuccess(Long userId, Long ticketId, BigDecimal amount, ChargeResult charge);
    PaymentResponse recordFailure(Long userId, BigDecimal amount, ChargeResult charge);

    //Money was taken but the ticket could not be created: give it back and keep a record
    PaymentResponse reverseCharge(Long userId, BigDecimal amount, ChargeResult charge, String reason);

    //Company cancelled the trip: full refund od the ticket's payment
    PaymentResponse refundTicketPayment(Long ticketId);

    List<PaymentResponse> getUserPayments(Long userId);

    PaymentResponse getPaymentByTicket(Long ticketId, Long userId);


}

