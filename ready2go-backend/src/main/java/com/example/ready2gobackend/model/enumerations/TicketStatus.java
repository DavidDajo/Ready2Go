package com.example.ready2gobackend.model.enumerations;

public enum TicketStatus {
    OPEN, //return ticked paid, no return slot chosen yet
    BOOKED, // seat(s) confirmed
    USED, // all legs used
    EXPIRED, // 30 days passed without use
    REFUNDED // trip cancelled by company
}
