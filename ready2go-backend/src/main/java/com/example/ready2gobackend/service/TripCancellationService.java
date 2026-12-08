package com.example.ready2gobackend.service;

// Admin-only. When a company cancels a trip:
// - the trip becomes CANCELLED (no longer searchable or bookable) and checkout holds are released
// - every OPEN/BOOKED ticket using it is fully refunded
// (exception: only the return leg was cancelled and the outbound leg was already used ->
// the ticket is reopened so the passenger can choose another return slot)
// - each affected passenger is notified through an event

import com.example.ready2gobackend.dto.TripCancellationResponse;

public interface TripCancellationService {

    TripCancellationResponse cancelTrip(Long tripId, Long adminId, String reason);

    //If some refunds failed, run this again. It only touches tickets that are still waiting.
    TripCancellationResponse retryPendingRefunds(Long tripId, Long adminId);
}
