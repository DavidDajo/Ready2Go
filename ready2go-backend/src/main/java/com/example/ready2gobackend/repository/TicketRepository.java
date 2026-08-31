package com.example.ready2gobackend.repository;

import com.example.ready2gobackend.model.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TicketRepository extends JpaRepository<Ticket, Long> {
    List<Ticket> findByUser_IdOrderByPurchaseDataDesc(Long userId);
    Optional<Ticket> findByQrToken(String qrToken);
}
