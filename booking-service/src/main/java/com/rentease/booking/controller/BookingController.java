package com.rentease.booking.controller;

import com.rentease.booking.model.Booking;
import com.rentease.booking.model.BookingRequest;
import com.rentease.booking.model.VehicleDto;
import com.rentease.booking.repository.BookingRepository;
import jakarta.validation.Valid;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingRepository repository;
    private final RestClient restClient = RestClient.create();
    private final String userServiceUrl;
    private final String vehicleServiceUrl;

    public BookingController(BookingRepository repository,
                             @Value("${user.service.url}") String userServiceUrl,
                             @Value("${vehicle.service.url}") String vehicleServiceUrl) {
        this.repository = repository;
        this.userServiceUrl = userServiceUrl;
        this.vehicleServiceUrl = vehicleServiceUrl;
    }

    // Create a booking: checks the user, checks the vehicle, reserves it, saves the booking as PENDING.
    // It becomes CONFIRMED when payment-service reports a successful payment.
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Booking create(@Valid @RequestBody BookingRequest request) {
        long days = ChronoUnit.DAYS.between(request.getStartDate(), request.getEndDate());
        if (days < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "endDate must be after startDate");
        }

        // 1. Ask user-service whether this customer exists
        checkUserExists(request.getUserId());

        // 2. Ask vehicle-service for the vehicle and check it is free
        VehicleDto vehicle = getVehicle(request.getVehicleId());
        if (!vehicle.isAvailable()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Vehicle " + vehicle.getId() + " is not available");
        }

        // 3. Tell vehicle-service to mark the vehicle as booked
        setVehicleAvailability(vehicle.getId(), false);

        // 4. Save the booking in our own database
        Booking booking = new Booking();
        booking.setUserId(request.getUserId());
        booking.setVehicleId(vehicle.getId());
        booking.setStartDate(request.getStartDate());
        booking.setEndDate(request.getEndDate());
        booking.setTotalCost(days * vehicle.getPricePerDay());
        booking.setStatus("PENDING");
        return repository.save(booking);
    }

    // List bookings, optionally for one user: /api/bookings?userId=1
    @GetMapping
    public List<Booking> getAll(@RequestParam(required = false) Long userId) {
        if (userId != null) {
            return repository.findByUserId(userId);
        }
        return repository.findAll();
    }

    // Get one booking
    @GetMapping("/{id}")
    public Booking getOne(@PathVariable Long id) {
        return find(id);
    }

    // Cancel a booking and make the vehicle available again
    @PutMapping("/{id}/cancel")
    public Booking cancel(@PathVariable Long id) {
        Booking booking = find(id);
        if (!"PENDING".equals(booking.getStatus()) && !"CONFIRMED".equals(booking.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Booking is " + booking.getStatus() + " and cannot be cancelled");
        }
        setVehicleAvailability(booking.getVehicleId(), true);
        booking.setStatus("CANCELLED");
        return repository.save(booking);
    }

    // Used by payment-service (PENDING to CONFIRMED) and rental-service (CONFIRMED to COMPLETED)
    @PutMapping("/{id}/status")
    public Booking updateStatus(@PathVariable Long id, @RequestParam String value) {
        Booking booking = find(id);
        String current = booking.getStatus();
        boolean allowed = ("CONFIRMED".equals(value) && "PENDING".equals(current))
                || ("COMPLETED".equals(value) && "CONFIRMED".equals(current));
        if (!allowed) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cannot change booking status from " + current + " to " + value);
        }
        booking.setStatus(value);
        return repository.save(booking);
    }

    private Booking find(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking " + id + " not found"));
    }

    // ---- calls to the other services (REST) ----

    private void checkUserExists(Long userId) {
        try {
            restClient.get()
                    .uri(userServiceUrl + "/api/users/{id}", userId)
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User " + userId + " not found");
        } catch (ResourceAccessException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "user-service is not running");
        }
    }

    private VehicleDto getVehicle(Long vehicleId) {
        try {
            VehicleDto vehicle = restClient.get()
                    .uri(vehicleServiceUrl + "/api/vehicles/{id}", vehicleId)
                    .retrieve()
                    .body(VehicleDto.class);
            if (vehicle == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehicle " + vehicleId + " not found");
            }
            return vehicle;
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehicle " + vehicleId + " not found");
        } catch (ResourceAccessException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "vehicle-service is not running");
        }
    }

    private void setVehicleAvailability(Long vehicleId, boolean available) {
        try {
            restClient.put()
                    .uri(vehicleServiceUrl + "/api/vehicles/{id}/availability?available={available}", vehicleId, available)
                    .retrieve()
                    .toBodilessEntity();
        } catch (ResourceAccessException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "vehicle-service is not running");
        }
    }
}
