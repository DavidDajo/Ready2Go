package com.example.ready2gobackend.repository;

import com.example.ready2gobackend.model.Trip;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface TripRepository extends JpaRepository<Trip, Long> {
    List<Trip> findByRoute_IdAndDepartureTimeAfterOrderByDepartureTimeAsc(
           Long routeId, LocalDateTime after);

    List<Trip> findByCompany_Id(Long companyId);
}
