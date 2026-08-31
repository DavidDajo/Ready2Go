package com.example.ready2gobackend.repository;

import com.example.ready2gobackend.model.BusRoute;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BusRouteRepository extends JpaRepository<BusRoute, Long> {
    List<BusRoute> findByFromCityIgnoreCaseAndToCityIgnoreCase(String fromCity, String toCity);
}
