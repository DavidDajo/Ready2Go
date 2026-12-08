package com.example.ready2gobackend.service.impl;

import com.example.ready2gobackend.dto.BusRouteRequest;
import com.example.ready2gobackend.dto.BusRouteResponse;
import com.example.ready2gobackend.exception.BadRequestException;
import com.example.ready2gobackend.exception.ResourceNotFoundException;
import com.example.ready2gobackend.model.BusRoute;
import com.example.ready2gobackend.repository.BusRouteRepository;
import com.example.ready2gobackend.service.BusRouteService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BusRouteServiceImpl implements BusRouteService {

    private final BusRouteRepository busRouteRepository;

    @Override
    @Transactional
    public BusRouteResponse createRoute(BusRouteRequest request) {
        String from = request.getFromCity().trim();
        String to = request.getToCity().trim();
        validate(from, to, null);

        BusRoute route = BusRoute.builder()
                .fromCity(from)
                .toCity(to)
                .build();

        return toResponse(busRouteRepository.save(route));
    }

    @Override
    public BusRouteResponse getRouteById(Long id) {
        return toResponse(findOrThrow(id));
    }

    @Override
    public List<BusRouteResponse> getAllRoutes() {
        return busRouteRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional
    public BusRouteResponse updateRoute(Long id, BusRouteRequest request) {
        BusRoute route = findOrThrow(id);
        String from = request.getFromCity().trim();
        String to = request.getToCity().trim();
        validate(from, to, route.getId());

        route.setFromCity(from);
        route.setToCity(to);
        return toResponse(busRouteRepository.save(route));
    }

    @Override
    public void deleteRoute(Long id) {
        if(!busRouteRepository.existsById(id)) {
            throw new ResourceNotFoundException("Route not found with id: " + id);
        }
        busRouteRepository.deleteById(id);
    }

    @Override
    public List<String> getFromCities() {
        return busRouteRepository.findAllFromCities();
    }

    @Override
    public List<String> getToCities() {
        return busRouteRepository.findAllToCities();
    }

    // --------  HELPER -------

    //2 more helpers

    private void validate(String from, String to, Long ignoreId) {
        if (from.equalsIgnoreCase(to)) {
            throw new BadRequestException("Departure and destination must be different cities");
        }
        busRouteRepository.findByFromCityIgnoreCaseAndToCityIgnoreCase(from, to)
                .filter(existing -> !existing.getId().equals(ignoreId))
                .ifPresent(existing -> {
                    throw new BadRequestException("Route already exist: " + from + " -> " + to);
                });
    }

    private BusRoute findOrThrow(Long id) {
        return busRouteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("BusRoute not found with id: " + id));
    }

    private BusRouteResponse toResponse(BusRoute busRoute) {
        return BusRouteResponse.builder()
                .id(busRoute.getId())
                .fromCity(busRoute.getFromCity())
                .toCity(busRoute.getToCity())
                .build();
    }
}
