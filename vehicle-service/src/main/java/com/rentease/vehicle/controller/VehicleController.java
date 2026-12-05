package com.rentease.vehicle.controller;

import com.rentease.vehicle.model.Vehicle;
import com.rentease.vehicle.repository.VehicleRepository;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/vehicles")
public class VehicleController {

    private final VehicleRepository repository;

    public VehicleController(VehicleRepository repository) {
        this.repository = repository;
    }

    // List all vehicles
    @GetMapping
    public List<Vehicle> getAll() {
        return repository.findAll();
    }

    // List only vehicles that can be booked now
    @GetMapping("/available")
    public List<Vehicle> getAvailable() {
        return repository.findByAvailableTrue();
    }

    // Get one vehicle
    @GetMapping("/{id}")
    public Vehicle getOne(@PathVariable Long id) {
        return find(id);
    }

    // Add a vehicle
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Vehicle create(@Valid @RequestBody Vehicle vehicle) {
        vehicle.setId(null);
        return repository.save(vehicle);
    }

    // Update a vehicle
    @PutMapping("/{id}")
    public Vehicle update(@PathVariable Long id, @Valid @RequestBody Vehicle updated) {
        Vehicle existing = find(id);
        existing.setRegistrationNumber(updated.getRegistrationNumber());
        existing.setMake(updated.getMake());
        existing.setModel(updated.getModel());
        existing.setType(updated.getType());
        existing.setPricePerDay(updated.getPricePerDay());
        existing.setAvailable(updated.isAvailable());
        return repository.save(existing);
    }

    // Used by booking-service to reserve or release a vehicle
    @PutMapping("/{id}/availability")
    public Vehicle setAvailability(@PathVariable Long id, @RequestParam boolean available) {
        Vehicle existing = find(id);
        existing.setAvailable(available);
        return repository.save(existing);
    }

    // Remove a vehicle
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        find(id);
        repository.deleteById(id);
    }

    private Vehicle find(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehicle " + id + " not found"));
    }
}
