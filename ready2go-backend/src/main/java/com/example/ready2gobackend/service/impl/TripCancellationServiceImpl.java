package com.example.ready2gobackend.service.impl;

import com.example.ready2gobackend.dto.PaymentResponse;
import com.example.ready2gobackend.dto.TripCancellationResponse;
import com.example.ready2gobackend.event.TicketAffectedByCancellationEvent;
import com.example.ready2gobackend.exception.BadRequestException;
import com.example.ready2gobackend.exception.ForbiddenException;
import com.example.ready2gobackend.exception.ResourceNotFoundException;
import com.example.ready2gobackend.model.Ticket;
import com.example.ready2gobackend.model.Trip;
import com.example.ready2gobackend.model.User;
import com.example.ready2gobackend.model.enumerations.CancellationOutcome;
import com.example.ready2gobackend.model.enumerations.Role;
import com.example.ready2gobackend.model.enumerations.TicketStatus;
import com.example.ready2gobackend.model.enumerations.TripStatus;
import com.example.ready2gobackend.repository.TicketRepository;
import com.example.ready2gobackend.repository.TripRepository;
import com.example.ready2gobackend.repository.UserRepository;
import com.example.ready2gobackend.service.PaymentService;
import com.example.ready2gobackend.service.SeatReservationService;
import com.example.ready2gobackend.service.TripCancellationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class TripCancellationServiceImpl implements TripCancellationService {

    // A reopened return ticket gets a fresh window to choose a new return slot
    private static final int REOPENED_RETURN_VALIDITY_DAYS = 30;
    private static final List<TicketStatus> PENDING = List.of(TicketStatus.OPEN, TicketStatus.BOOKED);

    private final TripRepository tripRepository;
    private final UserRepository userRepository;
    private final TicketRepository ticketRepository;
    private final SeatReservationService seatReservationService;
    private final PaymentService paymentService;
    private final ApplicationEventPublisher eventPublisher;
    private final TransactionTemplate transactionTemplate;

    public TripCancellationServiceImpl(TripRepository tripRepository, UserRepository userRepository, TicketRepository ticketRepository, SeatReservationService seatReservationService, PaymentService paymentService, ApplicationEventPublisher eventPublisher, PlatformTransactionManager transactionManager) {
        this.tripRepository = tripRepository;
        this.userRepository = userRepository;
        this.ticketRepository = ticketRepository;
        this.seatReservationService = seatReservationService;
        this.paymentService = paymentService;
        this.eventPublisher = eventPublisher;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }


    // Deliberately NOT one big transaction:
    // step 1 cancel the trip + release checkout holds (short transaction, commits first)
    // step 2 every ticket is refunded in its OWN transaction
    // so one failing refund never undoes the others, and the admin can simply retry the failed ones.

    @Override
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public TripCancellationResponse cancelTrip(Long tripId, Long adminId, String reason) {
        if(reason == null || reason.isBlank()) {
            throw new BadRequestException("A cancellation reason is required");
        }
        final String cleanReason = reason.trim();

        transactionTemplate.executeWithoutResult(status -> {
            requireAdmin(adminId);

            //Same row lock the seat logic uses: waits for any purchase that is confirming a seat right now
            Trip trip = tripRepository.findByIdForUpdate(tripId)
                    .orElseThrow(() -> new ResourceNotFoundException("Trip not found with id: " + tripId));
            if (trip.getStatus() == TripStatus.CANCELLED) {
                throw new BadRequestException("This trip is already cancelled");
            }
            if (!trip.getDepartureTime().isAfter(LocalDateTime.now())) {
                throw new BadRequestException("A trip that has already departed cannot be cancelled");
            }

            trip.setStatus(TripStatus.CANCELLED);
            trip.setCancelReason(cleanReason);
            trip.setCancelledAt(LocalDateTime.now());
            tripRepository.save(trip);

            // Users still in checkout can no longer pay for this trip
            int released = seatReservationService.releaseHeldSeatsOfTrip(tripId);
            log.info("Trip {} cancelled by admin {} ({} checkout holds released)", tripId, adminId, released);
        });

        return processTickets(tripId, cleanReason);
    }

    @Override
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public TripCancellationResponse retryPendingRefunds(Long tripId, Long adminId) {
        final String storedReason = transactionTemplate.execute(status -> {
            requireAdmin(adminId);
            Trip trip = tripRepository.findById(tripId)
                    .orElseThrow(() -> new ResourceNotFoundException("Trip not found with id: " + tripId));
            if(trip.getStatus() != TripStatus.CANCELLED) {
                throw new BadRequestException("This trip is not cancelled");
            }
            return trip.getCancelReason();
        });
        return processTickets(tripId, storedReason);
    }

    // ------------------ step 2: tickets -----------------

    private TripCancellationResponse processTickets(Long tripId, String reason) {
        List<Long> ticketIds = transactionTemplate.execute(status ->
            ticketRepository.findAffectedByTrip(tripId,PENDING).stream().map(Ticket::getId).toList());

        int refunded = 0;
        int reopened = 0;
        BigDecimal totalRefunded = BigDecimal.ZERO;
        List<Long> failed = new ArrayList<>();

        for(Long ticketId : ticketIds) {
            try {
                TicketOutcome outcome = transactionTemplate.execute(status -> processTicket(ticketId, tripId, reason));
                if(outcome == null) {
                    continue; //already handled by an earlier run
                }
                if(outcome.type() == CancellationOutcome.REFUNDED) {
                    refunded++;
                    totalRefunded = totalRefunded.add(outcome.refundedAmount());
                } else {
                    reopened++;
                }
            } catch (RuntimeException ex) {
                // Nothing of this ticket was committed, so a retry starts clean
                log.error("Refund failed for ticket {} of cancelled trip {}: {}", ticketId, tripId, ex.getMessage());
                failed.add(ticketId);
            }
        }
        return TripCancellationResponse.builder()
                .tripId(tripId)
                .tripStatus(TripStatus.CANCELLED)
                .reason(reason)
                .affectedTickets(ticketIds.size())
                .refundedTickets(refunded)
                .reopenedTickets(reopened)
                .totalRefunded(totalRefunded)
                .failedTicketIds(failed)
                .allProcessed(failed.isEmpty())
                .build();
    }

    // Runs inside its own transaction. Returns null if there was nothing left to do.
    private TicketOutcome processTicket(Long ticketId, Long tripId, String reason) {
        Ticket ticket = ticketRepository.findById(ticketId).orElse(null);
        if (ticket == null || !PENDING.contains(ticket.getStatus())) {
            return null;
        }

        boolean outboundCancelled = ticket.getTrip().getId().equals(tripId);
        boolean returnCancelled = ticket.getReturnTrip() != null && ticket.getReturnTrip().getId().equals(tripId);

        if(!outboundCancelled && !returnCancelled) {
            return null;
        }

        // Business rule:
        //   outbound trip cancelled -> the whole ticket is refunded (including a return leg already chosen)
        //   only the return leg cancelled -> the ticket is ALWAYS reopened (OPEN) so the passenger can pick
        //   another return slot, whether or not the outbound leg was already used
        if (outboundCancelled) {
            return refund(ticket, reason);
        }
        return reopenReturn(ticket, tripId, reason);
    }

    private TicketOutcome refund(Ticket ticket, String reason) {
        seatReservationService.releaseSeatsOfTicket(ticket.getId());

        ticket.setStatus(TicketStatus.REFUNDED);
        ticketRepository.save(ticket);

        // The card provider is called LAST: if anything above fails, nothing was refunded yet.
        // (With a real provider such as Stripe, pass an idempotency key here so a retry can never refund twice.)
        PaymentResponse payment = paymentService.refundTicketPayment(ticket.getId());

        eventPublisher.publishEvent(new TicketAffectedByCancellationEvent(
                ticket.getId(), CancellationOutcome.REFUNDED, payment.getAmount(),reason));

        return new TicketOutcome(CancellationOutcome.REFUNDED, payment.getAmount());
    }

    private TicketOutcome reopenReturn(Ticket ticket, Long cancelledTripId, String reason) {
        seatReservationService.releaseSeatOfTicketOnTrip(ticket.getId(), cancelledTripId);

        ticket.setReturnTrip(null);
        ticket.setReturnSeatNumber(null);
        ticket.setReturnDepartureTime(null);
        ticket.setReturnArrivalTime(null);
        ticket.setStatus(TicketStatus.OPEN);

        ticket.setExpiresAt(LocalDateTime.now().plusDays(REOPENED_RETURN_VALIDITY_DAYS));
        ticketRepository.save(ticket);

        eventPublisher.publishEvent(new TicketAffectedByCancellationEvent(
                ticket.getId(), CancellationOutcome.RETURN_REOPENED, BigDecimal.ZERO, reason));
        return new TicketOutcome(CancellationOutcome.RETURN_REOPENED, BigDecimal.ZERO);
    }

    // --------- helpers -----------
    private User requireAdmin(Long adminId) {
        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + adminId));
        if(admin.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Only an admin can cancel trips");
        }
        return admin;
    }

    private record TicketOutcome(CancellationOutcome type, BigDecimal refundedAmount){

    }
}
