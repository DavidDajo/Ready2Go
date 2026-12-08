package com.example.ready2gobackend.repository;

import com.example.ready2gobackend.model.Ticket;
import com.example.ready2gobackend.model.enumerations.TicketStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;


public interface TicketRepository extends JpaRepository<Ticket, Long> {

    // My tickets page
    List<Ticket> findByUser_IdOrderByPurchaseDateDesc(Long userId);

    // e.g. show only OPEN returns waiting for a date to be picked
    List<Ticket> findByUser_IdAndStatusOrderByPurchaseDateDesc(Long userId, TicketStatus status);

    // Driver QR scan
    Optional<Ticket> findByQrToken(String qrToken);

    // scheduled job: open return ticket whose 30 days have passed
    List<Ticket> findByStatusAndExpiresAtBefore(TicketStatus status, LocalDateTime time);

    // company cancels a trip: every ticket using it as outbound OR return leg
    @Query("""
            SELECT t FROM Ticket t
            WHERE (t.trip.id = :tripId OR t.returnTrip.id = :tripId)
                AND t.status IN :statuses
            """)
    List<Ticket> findAffectedByTrip(@Param("tripId") Long tripId,
                                    @Param("statuses")Collection<TicketStatus> statuses);
}
