package com.example.ready2gobackend.repository;

import com.example.ready2gobackend.model.BusRoute;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface BusRouteRepository extends JpaRepository<BusRoute, Long> {

    Optional<BusRoute> findByFromCityIgnoreCaseAndToCityIgnoreCase(String fromCity, String toCity);

    @Query("SELECT DISTINCT r.fromCity FROM BusRoute r ORDER BY r.fromCity")
    List<String> findAllFromCities();

    @Query("SELECT DISTINCT r.toCity FROM BusRoute r ORDER BY r.toCity")
    List<String> findAllToCities();
}
