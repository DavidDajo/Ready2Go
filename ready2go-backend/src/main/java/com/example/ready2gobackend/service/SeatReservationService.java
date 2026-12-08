package com.example.ready2gobackend.service;


import com.example.ready2gobackend.dto.SeatReservationResponse;

public interface SeatReservationService {

    //User picks a trip -> the next free seat number is held for 5 minutes
    SeatReservationResponse holdSeat(Long userId, Long tripId);

    //Used by checkout/payment: returns the hold only if it is still active, otherwise throws
    SeatReservationResponse getActiveHold(Long reservationId, Long userId);

    //User abandons checkout -> seat goes back immediately
    void releaseHold(Long reservationId, Long userId);

    //After successful payment: hold becomes a confirmed reservation linked to the ticket
    SeatReservationResponse confirmReservation(Long reservationId, Long userId, Long ticketId);

    //Open return ticket (already paid): user later picks the return trip, seat is confirmed directly
    SeatReservationResponse reserveConfirmedSeat(Long userId, Long tripId, Long ticketId);

    //Scheduled job: releases every hold older than 5 minutes. Returns how many were released.
    int releaseExpiredHolds();

    //Company cancelled the trip: every seat currently being held in checkout is released
    //(those users get "trip cancelled" instead of being able to pay). Returns how many.
    int releaseHeldSeatsOfTrip(Long tripId);

    //Refund of a whole ticket: all its confirmed seats (outbound and return) go back
    void releaseSeatsOfTicket(Long ticketId);

    //Only one leg of a ticket loses its seat (e.g. the return trip was cancelled)
    void releaseSeatOfTicketOnTrip(Long ticketId, Long tripId);
}
