package com.example.ready2gobackend.controller;

import com.example.ready2gobackend.dto.BusRouteRequest;
import com.example.ready2gobackend.dto.BusRouteResponse;
import com.example.ready2gobackend.security.AccessGuard;
import com.example.ready2gobackend.security.CurrentUserId;
import com.example.ready2gobackend.service.BusRouteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/routes")
@RequiredArgsConstructor
public class BusRouteController {

    private final BusRouteService busRouteService;
    private final AccessGuard accessGuard;

    // --- public --

    @GetMapping
    public List<BusRouteResponse> getAll() {
        return busRouteService.getAllRoutes();
    }

    // For the search form dropdowns
    @GetMapping("/cities/from")
    public List<String> getFromCities() {
        return busRouteService.getFromCities();
    }

    @GetMapping("/cities/to")
    public List<String> getToCities() {
        return busRouteService.getToCities();
    }

    @GetMapping("/{id}")
    public BusRouteResponse getById(@PathVariable("id") Long id) {
        return busRouteService.getRouteById(id);
    }

    // -----admin --

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BusRouteResponse create(@CurrentUserId Long userId,
                                   @Valid @RequestBody BusRouteRequest request) {
        accessGuard.requireAdmin(userId);
        return busRouteService.createRoute(request);
    }

    @PutMapping("/{id}")
    public BusRouteResponse update(@CurrentUserId Long userId, @PathVariable("id") Long id,
                                   @Valid @RequestBody BusRouteRequest request) {
        accessGuard.requireAdmin(userId);
        return busRouteService.updateRoute(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@CurrentUserId Long userId,
                       @PathVariable("id") Long id) {
        accessGuard.requireAdmin(userId);
        busRouteService.deleteRoute(id);
    }
}
