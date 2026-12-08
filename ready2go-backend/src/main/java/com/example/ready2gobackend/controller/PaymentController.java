package com.example.ready2gobackend.controller;

import com.example.ready2gobackend.dto.PaymentResponse;
import com.example.ready2gobackend.security.CurrentUserId;
import com.example.ready2gobackend.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    // Transaction history: receipts, failed attempts and refunds
    @GetMapping
    public List<PaymentResponse> myPayments(@CurrentUserId Long userId) {
        return paymentService.getUserPayments(userId);
    }

}
