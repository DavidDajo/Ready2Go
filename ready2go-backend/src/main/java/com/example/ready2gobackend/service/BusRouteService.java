package com.example.ready2gobackend.service;

import com.example.ready2gobackend.dto.BusRouteRequest;
import com.example.ready2gobackend.dto.BusRouteResponse;

import java.util.List;

public interface BusRouteService {
    BusRouteResponse createRoute(BusRouteRequest request);

    BusRouteResponse getRouteById(Long id);

    List<BusRouteResponse> getAllRoutes();

    BusRouteResponse updateRoute(Long id, BusRouteRequest request);

    void deleteRoute(Long id);

    //For the search form dropdowns
    List<String> getFromCities();

    List<String> getToCities();
}
