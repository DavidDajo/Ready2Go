package com.example.ready2gobackend.dto;

import com.example.ready2gobackend.model.enumerations.TripStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class TripCancellationResponse {

    private Long tripId;
    private TripStatus tripStatus;
    private String reason;

    //Counts for this run (a retry reports only the tickets it processed)
    private int affectedTickets;
    private int refundedTickets;
    private int reopenedTickets;
    private BigDecimal totalRefunded;

    //Tickets whose refund failed (e.g. card provider down). Run "retry" again for these.
    private List<Long> failedTicketIds;
    private boolean allProcessed;
}
