package com.example.ready2gobackend.controller;

import com.example.ready2gobackend.dto.TripCancelRequest;
import com.example.ready2gobackend.dto.TripCancellationResponse;
import com.example.ready2gobackend.dto.TripRequest;
import com.example.ready2gobackend.dto.TripResponse;
import com.example.ready2gobackend.security.AccessGuard;
import com.example.ready2gobackend.security.CurrentUserId;
import com.example.ready2gobackend.service.TripCancellationService;
import com.example.ready2gobackend.service.TripService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping("/api/trips")
@RequiredArgsConstructor
public class TripController {

    private final TripService tripService;
    private final TripCancellationService tripCancellationService;
    private final AccessGuard accessGuard;

    // ------- public -------

    // GET /api/trips/search?from=Skopje&to=Ohrid&date=2026-12-10&time=08:00 (time is optional)
    @GetMapping("/search")
    public List<TripResponse> search(@RequestParam("from") String from,
                                     @RequestParam("to") String to,
                                     @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)LocalDate date,
                                     @RequestParam(value = "time", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime time) {
        return tripService.searchTrips(from, to, date, time);
    }

    @GetMapping("/{id}")
    public TripResponse getById(@PathVariable("id") Long id) {
        return tripService.getTripById(id);
    }

    // --------- admin ----------

    @GetMapping
    public List<TripResponse> getAll(@CurrentUserId Long userId) {
        accessGuard.requireAdmin(userId);
        return tripService.getAllTrips();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TripResponse create(@CurrentUserId Long userId,
                               @Valid @RequestBody TripRequest request){
        accessGuard.requireAdmin(userId);
        return tripService.createTrip(request);
    }

    @PutMapping("/{id}")
    public TripResponse update(@CurrentUserId Long userId,
                               @PathVariable("id") Long id,
                               @Valid @RequestBody TripRequest request){
        accessGuard.requireAdmin(userId);
        return tripService.updateTrip(id, request);
    }

    //The company cancels the trip: tickets are refunded, passengers notified
    @PostMapping("/{id}/cancel")
    public TripCancellationResponse cancel(@CurrentUserId Long userId,
                                           @PathVariable("id") Long id,
                                           @Valid @RequestBody TripCancelRequest request){
        return tripCancellationService.cancelTrip(id, userId, request.getReason());
    }

    // Run again if some refunds failed the first time
    @PostMapping("/{id}/retry-refunds")
    public TripCancellationResponse retryRefunds(@CurrentUserId Long userId,
                                                 @PathVariable("id") Long id) {
        return tripCancellationService.retryPendingRefunds(id, userId);
    }
}

