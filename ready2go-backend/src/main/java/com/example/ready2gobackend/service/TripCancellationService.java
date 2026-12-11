package com.example.ready2gobackend.service;

import com.example.ready2gobackend.dto.TripCancellationResponse;

// Admin-only. When a company cancels a trip:
//   - the trip becomes CANCELLED (no longer searchable or bookable) and checkout holds are released
//   - outbound trip cancelled -> every OPEN/BOOKED ticket using it is fully refunded
//   - only the return leg cancelled -> the ticket is always reopened (outbound used or not),
//     so the passenger can choose another return slot
//   - each affected passenger is notified through an event
public interface TripCancellationService {

    TripCancellationResponse cancelTrip(Long tripId, Long adminId, String reason);

    //If some refunds failed, run this again. It only touches tickets that are still waiting.
    TripCancellationResponse retryPendingRefunds(Long tripId, Long adminId);
}
