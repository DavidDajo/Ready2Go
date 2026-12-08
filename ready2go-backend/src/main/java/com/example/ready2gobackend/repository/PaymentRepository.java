package com.example.ready2gobackend.repository;

import com.example.ready2gobackend.model.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByTicket_Id(Long ticketId);

    Optional<Payment> findByReceiptNumber(String receiptNumber);

    // Transaction history (includes filed attempts, which have no ticket)
    List<Payment> findByUser_IdOrderByCreatedAtDesc(Long userId);
}
