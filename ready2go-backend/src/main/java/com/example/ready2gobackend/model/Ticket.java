package com.example.ready2gobackend.model;

import com.example.ready2gobackend.model.enumerations.TicketStatus;
import com.example.ready2gobackend.model.enumerations.TicketType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "ticket")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "trip_id", nullable = false)
    private Trip trip;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "return_trip_id")
    private Trip returnTrip; // stays empty until the user picks a slot

    @Enumerated(EnumType.STRING)
    @Column(name = "ticket_type", nullable = false)
    private TicketType ticketType;

    @Column(name = "qr_token", nullable = false, unique = true)
    private String qrToken;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private TicketStatus status = TicketStatus.BOOKED;

    @Column(name = "seat_number")
    private Integer seatNumber;

    @Column(name = "return_seat_number")
    private Integer returnSeatNumber;

    @Column(name = "outbound_used_at")
    private LocalDateTime outboundUsedAt;

    @Column(name = "return_used_at")
    private LocalDateTime returnUsedAt;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    // Price snapshot
    @Column(name = "original_price", nullable = false)
    private BigDecimal originalPrice;

    @Column(name = "discount_percent", nullable = false)
    @Builder.Default
    private Integer discountPercent = 0;

    @Column(name = "final_price", nullable = false)
    private BigDecimal finalPrice;

    // Trip snapshot
    @Column(name = "from_city", nullable = false)
    private String fromCity;

    @Column(name = "to_city", nullable = false)
    private String toCity;

    @Column(name = "company_name", nullable = false)
    private String companyName;

    @Column(name = "departure_time", nullable = false)
    private LocalDateTime departureTime;

    @Column(name = "arrival_time", nullable = false)
    private LocalDateTime arrivalTime;

    @Column(name = "return_departure_time")
    private LocalDateTime returnDepartureTime;

    @Column(name = "return_arrival_time")
    private LocalDateTime returnArrivalTime;

    @Column(name = "purchase_date", updatable = false)
    @CreationTimestamp
    private LocalDateTime purchaseDate;
}

