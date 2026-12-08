package com.example.ready2gobackend.service.impl;

import com.example.ready2gobackend.dto.TripRequest;
import com.example.ready2gobackend.dto.TripResponse;
import com.example.ready2gobackend.exception.BadRequestException;
import com.example.ready2gobackend.exception.ResourceNotFoundException;
import com.example.ready2gobackend.model.BusRoute;
import com.example.ready2gobackend.model.Company;
import com.example.ready2gobackend.model.Trip;
import com.example.ready2gobackend.model.enumerations.TripStatus;
import com.example.ready2gobackend.repository.BusRouteRepository;
import com.example.ready2gobackend.repository.CompanyRepository;
import com.example.ready2gobackend.repository.TripRepository;
import com.example.ready2gobackend.service.TripService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TripServiceImpl implements TripService {

    // Tickets can only be bought up to 30 days before departure
    private static final int MAX_BOOKING_DAYS_AHEAD = 30;

    private final TripRepository tripRepository;
    private final BusRouteRepository busRouteRepository;
    private final CompanyRepository companyRepository;

    @Override
    @Transactional
    public TripResponse createTrip(TripRequest request) {
        validateTimes(request);
        if (request.getDepartureTime().isBefore(LocalDateTime.now())) {
            throw new BadRequestException("Departure time must be in the future");
        }

        Trip trip = Trip.builder()
                .route(findRoute(request.getRouteId()))
                .company(findCompany(request.getCompanyId()))
                .departureTime(request.getDepartureTime())
                .arrivalTime(request.getArrivalTime())
                .totalSeats(request.getTotalSeats())
                .availableSeats(request.getTotalSeats())
                .price(request.getPrice())
                .returnPrice(request.getReturnPrice())
                .status(TripStatus.SCHEDULED)
                .build();

        return toResponse(tripRepository.save(trip));
    }

    @Override
    public TripResponse getTripById(Long id) {
        return toResponse(findOrThrow(id));
    }

    @Override
    public List<TripResponse> getAllTrips() {
        return tripRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional
    public TripResponse updateTrip(Long id, TripRequest request) {
        Trip trip = findOrThrow(id);
        if(trip.getStatus() == TripStatus.CANCELLED){
            throw new BadRequestException("A cancelled trip cannot be edited");
        }
        validateTimes(request);

        //Seats already sold or temporarily held
        int booked = trip.getTotalSeats() - trip.getAvailableSeats();

        boolean routeChanged = !trip.getRoute().getId().equals(request.getRouteId());
        boolean companyChanged = !trip.getCompany().getId().equals(request.getCompanyId());
        if(booked > 0 && (routeChanged || companyChanged)) {
            throw new BadRequestException("Route and Company cannot be changed after seats were sold");
        }
        if(request.getTotalSeats() < booked) {
            throw new BadRequestException("Total seats cannot be lower than the " + booked + " seats already taken");
        }

        if (routeChanged) {
            trip.setRoute(findRoute(request.getRouteId()));
        }

        if (companyChanged) {
            trip.setCompany(findCompany(request.getCompanyId()));
        }

        trip.setDepartureTime(request.getDepartureTime());
        trip.setArrivalTime(request.getArrivalTime());
        trip.setTotalSeats(request.getTotalSeats());
        trip.setAvailableSeats(request.getTotalSeats() - booked);
        trip.setPrice(request.getPrice());
        trip.setReturnPrice(request.getReturnPrice());

        return toResponse(tripRepository.save(trip));
    }

    @Override
    public List<TripResponse> searchTrips(String fromCity, String toCity, LocalDate date, LocalTime fromTime) {
        return busRouteRepository
                .findByFromCityIgnoreCaseAndToCityIgnoreCase(fromCity.trim(), toCity.trim())
                .map(route -> searchInWindow(route.getId(), null, date, fromTime, LocalDateTime.now()))
                .orElse(List.of());
    }


    @Override
    public List<TripResponse> searchReturnOptions(Long outboundTripId, LocalDate date, LocalTime fromTime) {
        Trip outbound = findOrThrow(outboundTripId);
        BusRoute outboundRoute = outbound.getRoute();

        //Reverse route: B -> A
        return busRouteRepository
                .findByFromCityIgnoreCaseAndToCityIgnoreCase(outboundRoute.getToCity(), outboundRoute.getFromCity())
                .map(reverse -> searchInWindow(
                        reverse.getId(),
                        outbound.getCompany().getId(),
                        date,
                        fromTime,
                        outbound.getArrivalTime())) //return can't leave before the outbound arrives
                .orElse(List.of());
    }

    // ----------HELPERS ------------

    //companyId == null -> any company

    private List<TripResponse> searchInWindow(Long routeId, Long companyId, LocalDate date,
                                              LocalTime fromTime, LocalDateTime notBefore) {
        LocalDateTime rangeStart = date.atTime(fromTime != null ? fromTime : LocalTime.MIN);
        if(rangeStart.isBefore(notBefore)) {
            rangeStart = notBefore; // never show trips that already left
        }
        LocalDateTime rangeEnd = date.plusDays(1).atStartOfDay();

        //Trips further away than the booking window cannot be bought yet, so they are not listed
        LocalDateTime latestBookable = LocalDateTime.now().plusDays(MAX_BOOKING_DAYS_AHEAD);
        if (rangeEnd.isAfter(latestBookable)) {
            rangeEnd = latestBookable;
        }
        if(!rangeStart.isBefore(rangeEnd)) {
            return List.of();
        }

        List<Trip> trips = (companyId == null)
                ? tripRepository.searchAvailable(routeId, TripStatus.SCHEDULED, rangeStart, rangeEnd)
                : tripRepository.searchReturnOptions(routeId, companyId, TripStatus.SCHEDULED, rangeStart, rangeEnd);

        return trips.stream().map(this::toResponse).toList();
    }

    private void validateTimes(TripRequest request) {
        if(!request.getArrivalTime().isAfter(request.getDepartureTime())) {
            throw new BadRequestException("Arrival time must be after departure time");
        }
    }

    private Trip findOrThrow(Long id) {
        return tripRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Trip not found with id: " + id));
    }

    private BusRoute findRoute(Long id) {
        return busRouteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Route not found with id: " + id));
    }

    private Company findCompany(Long id) {
        return companyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found with id: " + id));
    }

    private TripResponse toResponse(Trip trip) {
        return TripResponse.builder()
                .id(trip.getId())
                .routeId(trip.getRoute().getId())
                .fromCity(trip.getRoute().getFromCity())
                .toCity(trip.getRoute().getToCity())
                .companyId(trip.getCompany().getId())
                .companyName(trip.getCompany().getName())
                .departureTime(trip.getDepartureTime())
                .arrivalTime(trip.getArrivalTime())
                .travelMinutes(Duration.between(trip.getDepartureTime(), trip.getArrivalTime()).toMinutes())
                .totalSeats(trip.getTotalSeats())
                .availableSeats(trip.getAvailableSeats())
                .price(trip.getPrice())
                .returnPrice(trip.getReturnPrice())
                .status(trip.getStatus())
                .build();

    }
}
