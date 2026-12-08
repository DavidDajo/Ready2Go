package com.example.ready2gobackend.repository;

import com.example.ready2gobackend.model.Trip;
import com.example.ready2gobackend.model.enumerations.TripStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TripRepository extends JpaRepository<Trip, Long>{

    // Scheduled trips on a route within a time window that still have seats.
    @Query("""
            SELECT t FROM Trip t
            JOIN FETCH t.company
            JOIN FETCH t.route
            WHERE t.route.id = :routeId
                AND t.status = :status
                AND t.availableSeats > 0
                AND t.departureTime >= :rangeStart
                AND t.departureTime < :rangeEnd
            ORDER BY t.departureTime ASC
            """)
    List<Trip> searchAvailable(@Param("routeId") Long routeId,
                               @Param("status") TripStatus status,
                               @Param("rangeStart") LocalDateTime rangeStart,
                               @Param("rangeEnd") LocalDateTime rangeEnd);


    // Open return ticket: only trips of the SAME company on the reverse route
    @Query("""
           SELECT t FROM Trip t
           JOIN FETCH t.company
           JOIN FETCH t.route
           WHERE t.route.id = :routeId
                AND t.company.id = :companyId
                AND t.status = :status
                AND t.availableSeats > 0
                AND t.departureTime >= :rangeStart
                AND t.departureTime < :rangeEnd
           ORDER BY t.departureTime ASC 
           """)

    List<Trip> searchReturnOptions(@Param("routeId") Long routeId,
                                   @Param("companyId") Long companyId,
                                   @Param("status") TripStatus status,
                                   @Param("rangeStart") LocalDateTime rangeStart,
                                   @Param("rangeEnd") LocalDateTime rangeEnd);



    // Used when assigning a seat: locks the trip row so two buyers can't get the same seat number
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM Trip t WHERE t.id = :id")
    Optional<Trip> findByIdForUpdate(@Param("id") Long id);

    // Admin
    List<Trip> findByCompany_IdOrderByDepartureTimeAsc(Long companyId);

    List<Trip> findByStatusAndDepartureTimeAfterOrderByDepartureTimeAsc(TripStatus status, LocalDateTime after);

}
