package com.example.ready2gobackend.service.impl;

import com.example.ready2gobackend.dto.*;
import com.example.ready2gobackend.event.PaymentFailedEvent;
import com.example.ready2gobackend.event.TicketPurchasedEvent;
import com.example.ready2gobackend.exception.BadRequestException;
import com.example.ready2gobackend.exception.ResourceNotFoundException;
import com.example.ready2gobackend.model.Ticket;
import com.example.ready2gobackend.model.Trip;
import com.example.ready2gobackend.model.User;
import com.example.ready2gobackend.model.enumerations.TicketLeg;
import com.example.ready2gobackend.model.enumerations.TicketStatus;
import com.example.ready2gobackend.model.enumerations.TicketType;
import com.example.ready2gobackend.model.enumerations.TripStatus;
import com.example.ready2gobackend.payment.ChargeResult;
import com.example.ready2gobackend.repository.TicketRepository;
import com.example.ready2gobackend.repository.TripRepository;
import com.example.ready2gobackend.repository.UserRepository;
import com.example.ready2gobackend.service.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

@Service
@Slf4j
@Transactional(readOnly = true)
public class TicketServiceImpl implements TicketService {

    private static final int STUDENT_DISCOUNT_PERCENT = 30;
    private static final int RETURN_VALIDITY_DAYS = 30;

    //Driver scans are accepted from 2 hours before departure until the trip arrives
    private static final Duration BOARDING_OPENS_BEFORE = Duration.ofHours(2);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final TicketRepository ticketRepository;
    private final TripRepository tripRepository;
    private final TripService tripService;
    private final UserRepository userRepository;
    private final UserService userService;
    private final SeatReservationService  seatReservationService;
    private final PaymentService paymentService;
    private final ApplicationEventPublisher eventPublisher;
    private final TransactionTemplate transactionTemplate;

    public TicketServiceImpl(TicketRepository ticketRepository,
                             TripRepository tripRepository, TripService tripService,
                             UserRepository userRepository,
                             UserService userService,
                             SeatReservationService seatReservationService,
                             PaymentService paymentService,
                             ApplicationEventPublisher eventPublisher,
                             PlatformTransactionManager transactionManager) {
        this.ticketRepository = ticketRepository;
        this.tripRepository = tripRepository;
        this.tripService = tripService;
        this.userRepository = userRepository;
        this.userService = userService;
        this.seatReservationService = seatReservationService;
        this.paymentService = paymentService;
        this.eventPublisher = eventPublisher;
        this.transactionTemplate = new  TransactionTemplate(transactionManager);
    }

    // =========== quote ===========


    @Override
    public PriceQuoteResponse getQuote(Long userId, Long reservationId, TicketType ticketType) {
        SeatReservationResponse hold = seatReservationService.getActiveHold(reservationId, userId);
        return computeQuote(userId, findTrip(hold.getTripId()), ticketType);
    }




    // ==================== purchase ===================

    // Runs WITHOUT one big transaction on purpose:
    // A) validate hold + price    (short transaction)
    // B) charge the card          (no DB transaction while we wait dor the bank)
    // C) create ticket + payment  (short transaction)
    // if C) fails after the card was charged, the charge is reversed.
    @Override
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public PurchaseResponse purchaseTicket(Long userId, PurchaseRequest request) {
        // A
        final PriceQuoteResponse quote = transactionTemplate.execute(status -> {
            SeatReservationResponse hold = seatReservationService.getActiveHold(request.getReservationId(), userId);
            return computeQuote(userId, findTrip(hold.getTripId()), request.getTicketType());
        });

        // B
        final ChargeResult charge = paymentService.charge(
                request.getPaymentToken(), quote.getFinalPrice(), "Ready2Go bus ticket");

        if(!charge.isSuccess()) {
            // The seat hold stays active, so the user can retry with another card until it expires
            PaymentResponse failed = transactionTemplate.execute(status -> {
                PaymentResponse payment = paymentService.recordFailure(userId, quote.getFinalPrice(), charge);
                eventPublisher.publishEvent(new PaymentFailedEvent(payment.getId(), userId, charge.getFailureReason()));
                return payment;
            });
            return PurchaseResponse.builder()
                    .success(false)
                    .message(charge.getFailureReason())
                    .payment(failed)
                    .build();
        }

        // C
        try {
            return transactionTemplate.execute(status -> completePurchase(userId, request, quote, charge));
        } catch (RuntimeException ex) {
            return reverseAfterFailure(userId, quote, charge, ex);
        }
    }

    private PurchaseResponse completePurchase(Long userId, PurchaseRequest request, PriceQuoteResponse quote, ChargeResult charge) {
        // Re-validate: the hold may have expired while the bank was processing the charge

        SeatReservationResponse hold = seatReservationService.getActiveHold(request.getReservationId(), userId);
        User user = findUser(userId);
        Trip trip = findTrip(hold.getTripId());

        boolean isReturn = request.getTicketType() == TicketType.RETURN;

        Ticket ticket = Ticket.builder()
                .user(user)
                .trip(trip)
                .ticketType(request.getTicketType())
                .qrToken(generateQrToken())
                // Open return: paid, but the return slot is chosen later from "My tickets"
                .status(isReturn ? TicketStatus.OPEN : TicketStatus.BOOKED)
                .seatNumber(hold.getSeatNumber())
                // Counted from the outbound DEPARTURE, not the purchase: a ticket bought 30 days ahead
                // still leaves the full 30 days to travel back
                .expiresAt(isReturn ? trip.getDepartureTime().plusDays(RETURN_VALIDITY_DAYS) : null)
                .originalPrice(quote.getOriginalPrice())
                .discountPercent(quote.getDiscountPercent())
                .finalPrice(quote.getFinalPrice())
                //Snapshot, so history never changes if the trip is edited later
                .fromCity(trip.getRoute().getFromCity())
                .toCity(trip.getRoute().getToCity())
                .companyName(trip.getCompany().getName())
                .departureTime(trip.getDepartureTime())
                .arrivalTime(trip.getArrivalTime())
                .build();
        Ticket saved = ticketRepository.save(ticket);

        seatReservationService.confirmReservation(request.getReservationId(),userId, saved.getId());
        PaymentResponse payment = paymentService.recordSuccess(userId, saved.getId(), quote.getFinalPrice(), charge);

        eventPublisher.publishEvent(new TicketPurchasedEvent(saved.getId(), payment.getId()));

        return PurchaseResponse.builder()
                .success(true)
                .message("Payment successful")
                .ticket(toResponse(saved))
                .payment(payment)
                .build();
    }


    private PurchaseResponse reverseAfterFailure(Long userId, PriceQuoteResponse quote, ChargeResult charge, RuntimeException cause) {
        String message = (cause instanceof BadRequestException)
                ? cause.getMessage()
                : "We could not complete your purchase";
        log.warn("Purchase failed after a successful charge ({}), reversing it: {}",
                charge.getProviderTxnId(), cause.getMessage());

        try {
            PaymentResponse reversed = transactionTemplate.execute(status -> {
                PaymentResponse payment = paymentService.reverseCharge(userId, quote.getFinalPrice(),charge, message);
                eventPublisher.publishEvent(new PaymentFailedEvent(payment.getId(), userId, message));
                return payment;
            });

            return PurchaseResponse.builder()
                    .success(false)
                    .message(message + ". Your payment was refunded.")
                    .payment(reversed)
                    .build();
        } catch (RuntimeException refundError) {
            log.error("MANUAL ACTION REQUIRED: charge {} succeeded, but ticket creation and the refund both failed",
                    charge.getProviderTxnId(),refundError);
            return PurchaseResponse.builder()
                    .success(false)
                    .message("We could not complete your purchase. Please contact support.")
                    .build();
        }
    }

    // ---------------- my tickets --------------


    @Override
    public List<TicketResponse> getUserTickets(Long userId) {
        return ticketRepository.findByUser_IdOrderByPurchaseDateDesc(userId)
                .stream().map(this::toResponse).toList();
    }


    @Override
    public TicketResponse getTicket(Long ticketId, Long userId) {
        return toResponse(ownedTicket(ticketId, userId));
    }



    // -------------------- open return ----------

    @Override
    @Transactional
    public TicketResponse selectReturnTrip(Long ticketId, Long userId, Long returnTripId) {
        Ticket ticket = ownedTicket(ticketId, userId);
        LocalDateTime now = LocalDateTime.now();

        if(ticket.getTicketType() != TicketType.RETURN) {
            throw new BadRequestException("This is not a return ticket");
        }
        if(ticket.getStatus() == TicketStatus.EXPIRED || (ticket.getExpiresAt() != null && !ticket.getExpiresAt().isAfter(now))) {
            throw new BadRequestException("This ticket has expired");
        }
        if(ticket.getStatus() != TicketStatus.OPEN) {
            throw new BadRequestException("A return trip was already selected for this ticket");
        }

        Trip outbound = ticket.getTrip();
        Trip returnTrip = findTrip(returnTripId);

        boolean reverseRoute =
                returnTrip.getRoute().getFromCity().equalsIgnoreCase(outbound.getRoute().getToCity())
                && returnTrip.getRoute().getToCity().equalsIgnoreCase(outbound.getRoute().getFromCity());

        if (!reverseRoute) {
            throw new BadRequestException("The return trip must be on the reverse route");
        }
        if(!returnTrip.getCompany().getId().equals(outbound.getCompany().getId())) {
            throw new BadRequestException("The return trip must be operated by the same company");
        }
        if(returnTrip.getStatus() != TripStatus.SCHEDULED) {
            throw new BadRequestException("This trip has been cancelled");
        }
        if(!returnTrip.getDepartureTime().isAfter(ticket.getArrivalTime())) {
            throw new BadRequestException("The return trip must depart after the outbound trip arrives");
        }
        if(returnTrip.getDepartureTime().isAfter(ticket.getExpiresAt())) {
            throw new BadRequestException("The return trip must depart within the " + RETURN_VALIDITY_DAYS + "- day validity of your ticket");
        }

        //Already paid, so the seat is confirmed straight away (no 5-minute hold)
        SeatReservationResponse seat =
                seatReservationService.reserveConfirmedSeat(userId, returnTripId, ticketId);

        ticket.setReturnTrip(returnTrip);
        ticket.setReturnSeatNumber(seat.getSeatNumber());
        ticket.setReturnDepartureTime(returnTrip.getDepartureTime());
        ticket.setReturnArrivalTime(returnTrip.getArrivalTime());
        ticket.setStatus(TicketStatus.BOOKED);

        return toResponse(ticketRepository.save(ticket));
    }

    @Override
    public List<TripResponse> getReturnOptions(Long ticketId, Long userId, LocalDate date, LocalTime fromTime) {
        Ticket ticket = ownedTicket(ticketId, userId);

        if(ticket.getTicketType() != TicketType.RETURN) {
            throw new BadRequestException("This is not a return ticket");
        }
        if(ticket.getStatus() == TicketStatus.EXPIRED || (ticket.getExpiresAt() != null && !ticket.getExpiresAt().isAfter(LocalDateTime.now()))){
            throw new BadRequestException("This ticket has expired");
        }
        if(ticket.getStatus() != TicketStatus.OPEN) {
            throw new BadRequestException("A return trip was already selected for this ticket");
        }

        //Same search as for any open return, minus the slots after this ticket's expiry
        // (selectReturnTrip would reject those anyway)
        return tripService.searchReturnOptions(ticket.getTrip().getId(), date, fromTime). stream()
                .filter(trip -> !trip.getDepartureTime().isAfter(ticket.getExpiresAt()))
                .toList();
    }


    // -------------------- driver scan -----------------------



    @Override
    @Transactional
    public TicketValidationResponse scanTicket(String qrToken) {
        Optional<Ticket> found = ticketRepository.findByQrToken(qrToken == null ? "" : qrToken.trim());
        if(found.isEmpty()) {
            return TicketValidationResponse.builder()
                    .valid(false)
                    .message("Ticket not found")
                    .build();
        }
        Ticket ticket = found.get();

        switch (ticket.getStatus()) {
            case REFUNDED -> {
                return invalid(ticket, "Ticket was refunded (trip cancelled)");
            }
            case EXPIRED -> {
                return invalid(ticket, "Ticket has expired");
            }
            case USED -> {
                return invalid(ticket, "Ticket was already used");
            }
            default -> {/* OPEN or BOOKED: check the legs below */}
        }

        LocalDateTime now = LocalDateTime.now();
        TicketLeg leg = null;
        if(ticket.getOutboundUsedAt() == null && inBoardingWindow(now, ticket.getDepartureTime(),ticket.getArrivalTime())) {
            leg = TicketLeg.OUTBOUND;
        } else if (ticket.getReturnTrip() != null && ticket.getReturnUsedAt() == null && inBoardingWindow(now, ticket.getReturnDepartureTime(), ticket.getReturnArrivalTime())) {
            leg = TicketLeg.RETURN;
        }
        if(leg == null) {
            return invalid(ticket, explainWhyNotValid(ticket));
        }

        // A cancelled trip is never valid, even if its refund has not been processed yet
        Trip legTrip = (leg == TicketLeg.OUTBOUND) ? ticket.getTrip() : ticket.getReturnTrip();
        if (legTrip.getStatus() == TripStatus.CANCELLED) {
            return invalid(ticket, "This trip was cancelled by the company");
        }


        if (leg == TicketLeg.OUTBOUND) {
            ticket.setOutboundUsedAt(now);
        } else {
            ticket.setReturnUsedAt(now);
        }
        boolean allLegsUsed = ticket.getOutboundUsedAt() != null && (ticket.getTicketType() == TicketType.ONE_WAY || ticket.getReturnUsedAt() != null);
        if(allLegsUsed) {
            ticket.setStatus(TicketStatus.USED);
        }
        ticketRepository.save(ticket);

        return legResponse(ticket, leg, true, "Ticket is valid");
    }

    // ------------- scheduled expiry ---------------

    @Override
    @Transactional
    public int expireOpenTickets() {
        List<Ticket> expired = ticketRepository.findByStatusAndExpiresAtBefore(TicketStatus.OPEN, LocalDateTime.now());
        expired.forEach(ticket -> ticket.setStatus(TicketStatus.EXPIRED));
        ticketRepository.saveAll(expired);
        return expired.size();
    }


    // ---------- helpers ------------

    private PriceQuoteResponse computeQuote(Long userId, Trip trip, TicketType ticketType) {
        BigDecimal base = (ticketType == TicketType.RETURN) ? trip.getReturnPrice() : trip.getPrice();
        if (base == null) {
            throw new BadRequestException("Return tickets are not available for this trip");
        }

        int discount = userService.hasActiveStudentDiscount(userId) ? STUDENT_DISCOUNT_PERCENT : 0;
        BigDecimal finalPrice = base
                .multiply(BigDecimal.valueOf(100 - discount))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

        return PriceQuoteResponse.builder()
                .originalPrice(base)
                .discountPercent(discount)
                .finalPrice(finalPrice)
                .build();
    }

    private static String generateQrToken() {
        byte[] bytes = new byte[24];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static boolean inBoardingWindow(LocalDateTime now, LocalDateTime departure, LocalDateTime arrival) {
        return departure != null && arrival != null
                && !now.isBefore(departure.minus(BOARDING_OPENS_BEFORE))
                && !now.isAfter(arrival);
    }


    private static String explainWhyNotValid(Ticket ticket) {
        if (ticket.getOutboundUsedAt() == null) {
            return "Not valid at this time. The trip departs " + ticket.getDepartureTime();
        }
        if (ticket.getReturnTrip() == null) {
            return "Outbound trip already used and no return trip has been selected";
        }
        if (ticket.getReturnUsedAt() != null) {
            return "Ticket was already used";
        }
        return "Return trip is not valid at this time. It departs " + ticket.getReturnDepartureTime();
    }

    private TicketValidationResponse invalid(Ticket ticket, String message) {
        return TicketValidationResponse.builder()
                .valid(false)
                .message(message)
                .ticketId(ticket.getId())
                .build();
    }


    private TicketValidationResponse legResponse(Ticket t, TicketLeg leg, boolean valid, String message) {
        boolean outbound = (leg == TicketLeg.OUTBOUND);
        return TicketValidationResponse.builder()
                .valid(valid)
                .message(message)
                .leg(leg)
                .ticketId(t.getId())
                .seatNumber(outbound ? t.getSeatNumber() : t.getReturnSeatNumber())
                .fromCity(outbound ? t.getFromCity() : t.getToCity())
                .toCity(outbound ? t.getToCity() : t.getFromCity())
                .departureTime(outbound ? t.getDepartureTime() : t.getReturnDepartureTime())
                .build();

    }

    private Ticket ownedTicket(Long ticketId, Long userId) {
        return ticketRepository.findById(ticketId)
                .filter(t -> t.getUser().getId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found with id: " + ticketId));
    }


    private Trip findTrip(Long id) {
        return tripRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Trip not found with id: " + id));
    }

    private User findUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }

    private TicketResponse toResponse(Ticket t) {
        return TicketResponse.builder()
                .id(t.getId())
                .qrToken(t.getQrToken())
                .ticketType(t.getTicketType())
                .status(t.getStatus())
                .fromCity(t.getFromCity())
                .toCity(t.getToCity())
                .companyName(t.getCompanyName())
                .departureTime(t.getDepartureTime())
                .arrivalTime(t.getArrivalTime())
                .seatNumber(t.getSeatNumber())
                .outboundUsed(t.getOutboundUsedAt() != null)
                .returnTripId(t.getReturnTrip() != null ? t.getReturnTrip().getId() : null)
                .returnDepartureTime(t.getReturnDepartureTime())
                .returnArrivalTime(t.getReturnArrivalTime())
                .returnSeatNumber(t.getReturnSeatNumber())
                .returnUsed(t.getReturnUsedAt() != null)
                .originalPrice(t.getOriginalPrice())
                .discountPercent(t.getDiscountPercent())
                .finalPrice(t.getFinalPrice())
                .expiresAt(t.getExpiresAt())
                .purchaseDate(t.getPurchaseDate())
                .build();
    }
}
