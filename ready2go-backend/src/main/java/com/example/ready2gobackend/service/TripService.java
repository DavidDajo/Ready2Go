package com.example.ready2gobackend.service;

import com.example.ready2gobackend.dto.TripRequest;
import com.example.ready2gobackend.dto.TripResponse;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

// Trips are never deleted (ticket history depends on them); a company cancels them instead.
// Cancellation + refunds will live in the booking/refund service.
public interface TripService {

    TripResponse createTrip(TripRequest request);

    TripResponse getTripById(Long id);

    List<TripResponse> getAllTrips();

    TripResponse updateTrip(Long id, TripRequest request);

    // Main search. fromTime is optional ("from this hour onward"); null = whole day.
    List<TripResponse> searchTrips(String fromCity, String toCity, LocalDate date, LocalTime fromTime);

    // Open return ticket: same company, reverse route, departing after the outbound trip arrives
    List<TripResponse> searchReturnOptions(Long outboundTripId, LocalDate date, LocalTime fromTime);
}
