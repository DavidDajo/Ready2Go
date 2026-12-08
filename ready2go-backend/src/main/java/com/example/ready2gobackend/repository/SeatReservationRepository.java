package com.example.ready2gobackend.repository;

import com.example.ready2gobackend.model.SeatReservation;
import com.example.ready2gobackend.model.enumerations.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SeatReservationRepository extends JpaRepository<SeatReservation, Long> {

    //Seat numbers currently taken on a trip (pass HELD + CONFIRMED)
    //The service picks the lowest number not in this list.
    @Query("""
            SELECT r.seatNumber FROM SeatReservation r
            WHERE r.trip.id = :tripId AND r.status IN :statuses
            """)
    List<Integer> findTakenSeatNumbers(@Param("tripId") Long tripId,
                                       @Param("statuses") Collection<ReservationStatus> statuses);
    //Scheduled job: holds older than 5 minutes
    //Release them one by one in the service so trip.availableSeats gets incremented back.
    List<SeatReservation> findByStatusAndExpiresAtBefore(ReservationStatus status, LocalDateTime time);

    //Expired holds of one trip, to clean up right before assigning a seat
    List<SeatReservation> findByTrip_IdAndStatusAndExpiresAtBefore(Long tripId, ReservationStatus status, LocalDateTime time);

    //The user's current hold(s) during checkout
    List<SeatReservation> findByUser_IdAndStatus(Long userId, ReservationStatus status);

    // All reservations of one trip in a given state (e.g. every HELD seat when the trip is cancelled)
    List<SeatReservation> findByTrip_IdAndStatus(Long tripId, ReservationStatus status);

    //Attach/confirm reservations once the ticket is created
    List<SeatReservation> findByTicket_Id(Long ticketId);

    Optional<SeatReservation> findByIdAndUser_Id(Long id, Long userId);

    //One ticket per user per trip: does the user already hold or own a seat on this trip?
    //Backed by the partial unique index uq_user_active_trip.
    boolean existsByTrip_IdAndUser_IdAndStatusIn(Long tripId, Long userId, Collection<ReservationStatus> statuses);
}
