package com.example.ready2gobackend.controller;

import com.example.ready2gobackend.dto.ReservationRequest;
import com.example.ready2gobackend.dto.SeatReservationResponse;
import com.example.ready2gobackend.security.CurrentUserId;
import com.example.ready2gobackend.service.SeatReservationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

//The 5-minute seat hold during checkout
@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final SeatReservationService seatReservationService;

    //User picks a trip: the next free seat is held for 5 minutes
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SeatReservationResponse hold(@CurrentUserId Long userId,
                                        @Valid @RequestBody ReservationRequest request) {
        return seatReservationService.holdSeat(userId, request.getTripId());
    }

    // For the checkout countdown (secondsRemaining)
    @GetMapping("/{id}")
    public SeatReservationResponse getHold(@CurrentUserId Long userId,
                                           @PathVariable("id") Long id) {
        return seatReservationService.getActiveHold(id, userId);
    }

    // User leaves checkout: the seat is freed immediately
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void release(@CurrentUserId Long userId, @PathVariable("id") Long id) {
        seatReservationService.releaseHold(id, userId);
    }
}
