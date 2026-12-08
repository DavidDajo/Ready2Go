package com.example.ready2gobackend.model.enumerations;

//What happened to one ticket when the company cancelled a trip
public enum CancellationOutcome {
    REFUNDED, // full refund, ticket is REFUNDED
    RETURN_REOPENED // outbound was already used; return leg cancelled -> passenger picks a new return slot
}
