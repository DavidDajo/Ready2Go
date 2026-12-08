package com.example.ready2gobackend.service.impl;

import com.example.ready2gobackend.dto.PaymentResponse;
import com.example.ready2gobackend.exception.BadRequestException;
import com.example.ready2gobackend.exception.ResourceNotFoundException;
import com.example.ready2gobackend.model.Payment;
import com.example.ready2gobackend.model.Ticket;
import com.example.ready2gobackend.model.User;
import com.example.ready2gobackend.model.enumerations.PaymentStatus;
import com.example.ready2gobackend.payment.ChargeResult;
import com.example.ready2gobackend.payment.PaymentGateway;
import com.example.ready2gobackend.repository.PaymentRepository;
import com.example.ready2gobackend.repository.TicketRepository;
import com.example.ready2gobackend.repository.UserRepository;
import com.example.ready2gobackend.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;
    private final TicketRepository ticketRepository;
    private final PaymentGateway paymentGateway;


    @Override
    @Transactional(propagation = Propagation.NOT_SUPPORTED) // no DB connection held while waiting for the provider
    public ChargeResult charge(String paymentToken, BigDecimal amount, String description) {
        return paymentGateway.charge(paymentToken, amount, description);
    }

    @Override
    @Transactional
    public PaymentResponse recordSuccess(Long userId, Long ticketId, BigDecimal amount, ChargeResult charge) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found with id: " + ticketId));

        Payment payment = Payment.builder()
                .user(findUser(userId))
                .ticket(ticket)
                .amount(amount)
                .status(PaymentStatus.SUCCESS)
                .receiptNumber(newReceiptNumber())
                .cardLast4(charge.getCardLast4())
                .providerTxnId(charge.getProviderTxnId())
                .build();
        return toResponse(paymentRepository.save(payment));
    }

    @Override
    @Transactional
    public PaymentResponse recordFailure(Long userId, BigDecimal amount, ChargeResult charge) {
        Payment payment = Payment.builder()
                .user(findUser(userId))
                .amount(amount)
                .status(PaymentStatus.FAILED)
                .cardLast4(charge.getCardLast4())
                .providerTxnId(charge.getProviderTxnId())
                .failureReason(charge.getFailureReason())
                .build();
        return toResponse(paymentRepository.save(payment));
    }

    @Override
    public PaymentResponse reverseCharge(Long userId, BigDecimal amount, ChargeResult charge, String reason) {
        paymentGateway.refund(charge.getProviderTxnId());

        Payment payment = Payment.builder()
                .user(findUser(userId))
                .amount(amount)
                .status(PaymentStatus.REFUNDED)
                .cardLast4(charge.getCardLast4())
                .providerTxnId(charge.getProviderTxnId())
                .failureReason(reason)
                .refundedAt(LocalDateTime.now())
                .build();
        return toResponse(paymentRepository.save(payment));
    }

    @Override
    @Transactional
    public PaymentResponse refundTicketPayment(Long ticketId) {
        Payment payment = paymentRepository.findByTicket_Id(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("No payment found for ticket " + ticketId));

        if(payment.getStatus() != PaymentStatus.SUCCESS) {
            throw new BadRequestException("This payment cannot be refunded (status: " + payment.getStatus() + ")");
        }

        paymentGateway.refund(payment.getProviderTxnId());
        payment.setStatus(PaymentStatus.REFUNDED);
        payment.setRefundedAt(LocalDateTime.now());
        return toResponse(paymentRepository.save(payment));
    }

    @Override
    public List<PaymentResponse> getUserPayments(Long userId) {
        return paymentRepository.findByUser_IdOrderByCreatedAtDesc(userId)
                .stream().map(this::toResponse).toList();
    }

    @Override
    public PaymentResponse getPaymentByTicket(Long ticketId, Long userId) {
        Payment payment = paymentRepository.findByTicket_Id(ticketId)
                .filter(p -> p.getUser().getId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("No payment found for ticket " + ticketId));
        return toResponse(payment);
    }

    // ------------ helper -------------

    private User findUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }

    // e.g. RCP-20261125-3F9A1C7B
    private static String newReceiptNumber() {
        String date = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String random = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        return "RCP-" + date + "-" + random;
    }

    private PaymentResponse toResponse(Payment p) {
        return PaymentResponse.builder()
                .id(p.getId())
                .ticketId(p.getTicket() != null ? p.getTicket().getId() : null)
                .amount(p.getAmount())
                .status(p.getStatus())
                .receiptNumber(p.getReceiptNumber())
                .cardLast4(p.getCardLast4())
                .failureReason(p.getFailureReason())
                .createdAt(p.getCreatedAt())
                .refundedAt(p.getRefundedAt())
                .build();
    }
}
