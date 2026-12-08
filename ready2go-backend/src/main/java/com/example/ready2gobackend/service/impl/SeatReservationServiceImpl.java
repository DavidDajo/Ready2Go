package com.example.ready2gobackend.service.impl;

import com.example.ready2gobackend.dto.SeatReservationResponse;
import com.example.ready2gobackend.exception.BadRequestException;
import com.example.ready2gobackend.exception.ForbiddenException;
import com.example.ready2gobackend.exception.ResourceNotFoundException;
import com.example.ready2gobackend.model.SeatReservation;
import com.example.ready2gobackend.model.Ticket;
import com.example.ready2gobackend.model.Trip;
import com.example.ready2gobackend.model.User;
import com.example.ready2gobackend.model.enumerations.ReservationStatus;
import com.example.ready2gobackend.model.enumerations.TripStatus;
import com.example.ready2gobackend.repository.SeatReservationRepository;
import com.example.ready2gobackend.repository.TicketRepository;
import com.example.ready2gobackend.repository.TripRepository;
import com.example.ready2gobackend.repository.UserRepository;
import com.example.ready2gobackend.service.SeatReservationService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SeatReservationServiceImpl implements SeatReservationService {

    private static final int HOLD_MINUTES = 5;
    private static final int MAX_ACTIVE_HOLDS_PER_USER = 3;
    // Tickets can only be bought up to 30 days before departure. This also applies to choosing the return slot:
    // a return trip appears in the options (and can be booked) once it is within 30 days.
    private static final int MAX_BOOKING_DAYS_AHEAD = 30;
    private static final List<ReservationStatus> TAKEN =
            List.of(ReservationStatus.HELD, ReservationStatus.CONFIRMED);

    private final SeatReservationRepository reservationRepository;
    private final TripRepository tripRepository;
    private final UserRepository userRepository;
    private final TicketRepository ticketRepository;

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional
    public SeatReservationResponse holdSeat(Long userId, Long tripId) {
        User user = findUser(userId);
        Trip trip = lockTrip(tripId);  // serializes everyone booking this trip
        validateBookable(trip);

        LocalDateTime now = LocalDateTime.now();
        releaseExpiredHoldsOf(trip,now); // free seats of abandoned checkouts first

        List<SeatReservation> liveHolds = reservationRepository.findByUser_IdAndStatus(userId, ReservationStatus.HELD)
                .stream().filter(r -> r.getExpiresAt().isAfter(now)).toList();

        // Clicking the same trip twice just returns the existing hold
        for (SeatReservation hold : liveHolds) {
            if (hold.getTrip().getId().equals(tripId)) {
                return toResponse(hold);
            }
        }
        requireNoSeatOnTrip(userId, tripId);
        if (liveHolds.size() >= MAX_ACTIVE_HOLDS_PER_USER) {
            throw new BadRequestException("Too many active reservations. Finish or cancel one first");
        }

        return toResponse(allocate(user, trip, null, ReservationStatus.HELD, now.plusMinutes(HOLD_MINUTES)));
    }

    @Override
    public SeatReservationResponse getActiveHold(Long reservationId, Long userId) {

        SeatReservation reservation = ownedReservation(reservationId, userId);
        if (reservation.getTrip().getStatus() == TripStatus.CANCELLED) {
            throw new BadRequestException("This trip has been cancelled");
        }
        if (reservation.getStatus() != ReservationStatus.HELD
                || !reservation.getExpiresAt().isAfter(LocalDateTime.now())) {
            throw new BadRequestException("Your reservation expired. Please select the trip again");
        }
        return toResponse(reservation);
    }



    @Override
    @Transactional
    public void releaseHold(Long reservationId, Long userId) {
        SeatReservation reservation =  ownedReservation(reservationId, userId);
        Trip trip = lockTrip(reservation.getTrip().getId());
        entityManager.refresh(reservation); // re-read after the lock

        if(reservation.getStatus() == ReservationStatus.HELD) {
            release(reservation, trip);
        }
    }

    @Override
    @Transactional
    public SeatReservationResponse confirmReservation(Long reservationId, Long userId, Long ticketId) {
        SeatReservation reservation = ownedReservation(reservationId, userId);
        lockTrip(reservation.getTrip().getId());
        entityManager.refresh(reservation); // the cleanup job may have released it meanwhile

        if (reservation.getStatus() != ReservationStatus.HELD) {
            throw new BadRequestException("This reservation is no longer active");
        }
        if(!reservation.getExpiresAt().isAfter(LocalDateTime.now())) {
            throw new BadRequestException("Your reservation expired. Please select the trip again");
        }

        Ticket ticket = findTicketOf(ticketId, userId);
        reservation.setTicket(ticket);
        reservation.setStatus(ReservationStatus.CONFIRMED);
        return toResponse(reservationRepository.save(reservation));
    }



    @Override
    @Transactional
    public SeatReservationResponse reserveConfirmedSeat(Long userId, Long tripId, Long ticketId) {
        User user = findUser(userId);
        Ticket ticket = findTicketOf(ticketId, userId);
        Trip trip = lockTrip(tripId);
        validateBookable(trip);

        LocalDateTime now = LocalDateTime.now();
        releaseExpiredHoldsOf(trip,now);
        requireNoSeatOnTrip(userId, tripId);

        // Already paid -> no hold period; expiresAt is irrelevant for confirmed rows
        return toResponse(allocate(user, trip, ticket, ReservationStatus.CONFIRMED, now));
    }

    @Override
    @Transactional
    public int releaseExpiredHolds() {
        LocalDateTime now = LocalDateTime.now();

        //Process in trip order so concurrent jobs/users lock trips in a consistent order
        List<Long> ids = reservationRepository.findByStatusAndExpiresAtBefore(ReservationStatus.HELD, now)
                .stream()
                .sorted(Comparator.comparing(r -> r.getTrip().getId()))
                .map(SeatReservation::getId)
                .toList();

        int released = 0;
        for (Long id : ids) {
            if(releaseIfStillExpired(id, now)) {
                released++;
            }
        }
        return released;
    }

    // ---------- trip cancellation / refunds ------------

    @Override
    @Transactional
    public int releaseHeldSeatsOfTrip(Long tripId) {
        Trip trip = lockTrip(tripId);
        List<SeatReservation> holds = reservationRepository.findByTrip_IdAndStatus(tripId, ReservationStatus.HELD);
        holds.forEach(hold -> release(hold, trip));
        return holds.size();
    }

    @Override
    @Transactional
    public void releaseSeatsOfTicket(Long ticketId) {
        releaseConfirmed(reservationRepository.findByTicket_Id(ticketId));
    }

    @Override
    @Transactional
    public void releaseSeatOfTicketOnTrip(Long ticketId, Long tripId) {
        releaseConfirmed(reservationRepository.findByTicket_Id(ticketId).stream()
                .filter(r -> r.getTrip().getId().equals(tripId))
                .toList());
    }

    //Gives confirmed seats back. Trips are locked in id order, so two cancellations running at the
    //same time (tickets spanning both trips) cannot deadlock each other.
    private void releaseConfirmed(List<SeatReservation> reservations) {
        List<SeatReservation> confirmed = reservations.stream()
                .filter(r -> r.getStatus() == ReservationStatus.CONFIRMED)
                .sorted(Comparator.comparing(r -> r.getTrip().getId()))
                .toList();

        for (SeatReservation reservation : confirmed) {
            Trip trip = lockTrip(reservation.getTrip().getId());
            entityManager.refresh(reservation);
            if(reservation.getStatus() == ReservationStatus.CONFIRMED) {
                release(reservation, trip);
            }
        }
    }

    // ------------- core seat logic -------------

    //Picks the lowest free seat number and decrements the trip's counter.
    //Caller must already hold the trip lock.
    private SeatReservation allocate(User user, Trip trip, Ticket ticket,
                                     ReservationStatus status, LocalDateTime expiresAt) {
        if (trip.getAvailableSeats() <= 0) {
            throw new BadRequestException("This trip is fully booked");
        }

        Set<Integer> taken = new HashSet<>(reservationRepository.findTakenSeatNumbers(trip.getId(), TAKEN));
        int seatNumber = IntStream.rangeClosed(1, trip.getTotalSeats())
                .filter(n -> !taken.contains(n))
                .findFirst()
                .orElseThrow(() -> new BadRequestException("This trip is fully booked"));

        trip.setAvailableSeats(trip.getAvailableSeats() - 1);
        tripRepository.save(trip);

        SeatReservation reservation = SeatReservation.builder()
                .trip(trip)
                .user(user)
                .ticket(ticket)
                .seatNumber(seatNumber)
                .status(status)
                .expiresAt(expiresAt)
                .build();
        return reservationRepository.save(reservation);
    }


    // Marks the hold RELEASED and gives the seat back. Caller must hold the trip lock.

    private void release(SeatReservation reservation, Trip trip) {
        reservation.setStatus(ReservationStatus.RELEASED);
        reservationRepository.save(reservation);

        trip.setAvailableSeats(Math.min(trip.getTotalSeats(), trip.getAvailableSeats() + 1));
        tripRepository.save(trip);
    }

    private void releaseExpiredHoldsOf(Trip trip, LocalDateTime now) {
        reservationRepository.findByTrip_IdAndStatusAndExpiresAtBefore(trip.getId(), ReservationStatus.HELD, now)
                .forEach(r -> release(r, trip));
    }

    private boolean releaseIfStillExpired(Long reservationId, LocalDateTime now) {
        SeatReservation reservation = reservationRepository.findById(reservationId).orElse(null);
        if (reservation == null) {
            return false;
        }
        Trip trip = lockTrip(reservation.getTrip().getId());
        entityManager.refresh(reservation); // it may have been confirmed while we waited for the lock

        if (reservation.getStatus() != ReservationStatus.HELD || !reservation.getExpiresAt().isBefore(now)) {
            return false;
        }
        release(reservation, trip);
        return true;
    }



    // ------------- helpers ------------

    private Trip lockTrip(Long tripId) {
        return tripRepository.findByIdForUpdate(tripId)
                .orElseThrow(() -> new ResourceNotFoundException("Trip not found with id: " + tripId));
    }

    private void validateBookable(Trip trip) {
        if(trip.getStatus() != TripStatus.SCHEDULED) {
            throw new BadRequestException("This trip has been cancelled");
        }

        if(!trip.getDepartureTime().isAfter(LocalDateTime.now())){
            throw new BadRequestException("This trip has already departed");
        }

        if(trip.getDepartureTime().isAfter(LocalDateTime.now().plusDays(MAX_BOOKING_DAYS_AHEAD))) {
            throw new BadRequestException("Tickets can only be bought at most " + MAX_BOOKING_DAYS_AHEAD + " days before departure");
        }
    }

    // One ticket per user per trip, outbound and return legs alike (both live in seat_reservation).
    // Caller holds the trip lock and has already released expired holds, so only live seats count.
    // The partial unique index uq_user_active_trip enforces the same rule in the database.
    private void requireNoSeatOnTrip(Long userId, Long tripId) {
        if (reservationRepository.existsByTrip_IdAndUser_IdAndStatusIn(tripId, userId, TAKEN)) {
            throw new BadRequestException("You already have a ticket or an active reservation for this trip");
        }
    }

    private SeatReservation ownedReservation(Long reservationId, Long userId) {
        return reservationRepository.findByIdAndUser_Id(reservationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation not found with id: " + reservationId));
    }

    private Ticket findTicketOf(Long ticketId, Long userId) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found with id: " + ticketId));
        if (!ticket.getUser().getId().equals(userId)) {
            throw new ForbiddenException("This ticket does not belong to you");
        }
        return ticket;
    }

    private User findUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }

    private SeatReservationResponse toResponse(SeatReservation r) {
        long secondsRemaining = r.getStatus() == ReservationStatus.HELD
                ? Math.max(0, Duration.between(LocalDateTime.now(), r.getExpiresAt()).getSeconds()) : 0;

        return SeatReservationResponse.builder()
                .id(r.getId())
                .tripId(r.getTrip().getId())
                .seatNumber(r.getSeatNumber())
                .status(r.getStatus())
                .expiresAt(r.getExpiresAt())
                .secondsRemaining(secondsRemaining)
                .build();
    }


}
