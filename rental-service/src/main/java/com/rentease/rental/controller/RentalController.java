package com.rentease.rental.controller;

import com.rentease.rental.model.BookingDto;
import com.rentease.rental.model.LateFeeBody;
import com.rentease.rental.model.Rental;
import com.rentease.rental.model.ReturnRequest;
import com.rentease.rental.model.VehicleDto;
import com.rentease.rental.repository.RentalRepository;
import jakarta.validation.Valid;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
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
@RequestMapping("/api/rentals")
public class RentalController {

    private static final Logger log = LoggerFactory.getLogger(RentalController.class);

    // The late fee for each late day is 1.5 times the normal price per day
    private static final double LATE_FEE_MULTIPLIER = 1.5;

    private final RentalRepository repository;
    private final RestClient restClient = RestClient.create();
    private final String bookingServiceUrl;
    private final String vehicleServiceUrl;
    private final String paymentServiceUrl;

    public RentalController(RentalRepository repository,
                            @Value("${booking.service.url}") String bookingServiceUrl,
                            @Value("${vehicle.service.url}") String vehicleServiceUrl,
                            @Value("${payment.service.url}") String paymentServiceUrl) {
        this.repository = repository;
        this.bookingServiceUrl = bookingServiceUrl;
        this.vehicleServiceUrl = vehicleServiceUrl;
        this.paymentServiceUrl = paymentServiceUrl;
    }

    // The provider records a vehicle return (scenario 05)
    @PostMapping("/return")
    @ResponseStatus(HttpStatus.CREATED)
    public Rental returnVehicle(@Valid @RequestBody ReturnRequest request) {
        // 1. Check the booking: it must be paid (CONFIRMED) and not returned yet
        BookingDto booking = getBooking(request.getBookingId());
        if ("PENDING".equals(booking.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Booking " + booking.getId() + " has not been paid yet");
        }
        if (!"CONFIRMED".equals(booking.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Booking " + booking.getId() + " is " + booking.getStatus() + " and cannot be returned");
        }
        if (repository.existsByBookingId(booking.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Booking " + booking.getId() + " was already returned");
        }
        if (request.getActualReturnDate().isBefore(booking.getStartDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Return date cannot be before the pick-up date");
        }

        // 2. Compare the actual return date with the scheduled one and work out the late fee
        long lateDays = Math.max(0, ChronoUnit.DAYS.between(booking.getEndDate(), request.getActualReturnDate()));
        VehicleDto vehicle = getVehicle(booking.getVehicleId());
        double lateFee = Math.round(lateDays * vehicle.getPricePerDay() * LATE_FEE_MULTIPLIER * 100.0) / 100.0;

        // 3. If there is a late fee, ask payment-service to charge it
        if (lateFee > 0) {
            chargeLateFee(booking.getId(), lateFee);
        }

        // 4. Mark the booking as completed
        completeBooking(booking.getId());

        // 5. Update the vehicle: available again if in good condition, otherwise kept unavailable for repair
        setVehicleAvailability(vehicle.getId(), "GOOD".equals(request.getVehicleCondition()));

        // 6. Save the rental record
        Rental rental = new Rental();
        rental.setBookingId(booking.getId());
        rental.setUserId(booking.getUserId());
        rental.setVehicleId(booking.getVehicleId());
        rental.setScheduledReturnDate(booking.getEndDate());
        rental.setActualReturnDate(request.getActualReturnDate());
        rental.setLateDays(lateDays);
        rental.setLateFee(lateFee);
        rental.setVehicleCondition(request.getVehicleCondition());
        rental.setNotes(request.getNotes());
        rental.setStatus("COMPLETED");
        Rental saved = repository.save(rental);

        // 7. Notification (simulated: printed in the console)
        log.info("NOTIFICATION to user {}: rental for booking {} completed. Late fee: {}.",
                saved.getUserId(), saved.getBookingId(), saved.getLateFee());
        return saved;
    }

    // List rentals. Optional filters: ?userId=1 or ?bookingId=1
    @GetMapping
    public List<Rental> getAll(@RequestParam(required = false) Long userId,
                               @RequestParam(required = false) Long bookingId) {
        if (bookingId != null) {
            return repository.findByBookingId(bookingId);
        }
        if (userId != null) {
            return repository.findByUserId(userId);
        }
        return repository.findAll();
    }

    @GetMapping("/{id}")
    public Rental getOne(@PathVariable Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Rental " + id + " not found"));
    }

    // ---- calls to the other services (REST) ----

    private BookingDto getBooking(Long bookingId) {
        try {
            BookingDto booking = restClient.get()
                    .uri(bookingServiceUrl + "/api/bookings/{id}", bookingId)
                    .retrieve()
                    .body(BookingDto.class);
            if (booking == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking " + bookingId + " not found");
            }
            return booking;
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking " + bookingId + " not found");
        } catch (ResourceAccessException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "booking-service is not running");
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

    private void chargeLateFee(Long bookingId, double amount) {
        try {
            restClient.post()
                    .uri(paymentServiceUrl + "/api/payments/late-fee")
                    .body(new LateFeeBody(bookingId, amount))
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "payment-service could not charge the late fee");
        } catch (ResourceAccessException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "payment-service is not running");
        }
    }

    private void completeBooking(Long bookingId) {
        try {
            restClient.put()
                    .uri(bookingServiceUrl + "/api/bookings/{id}/status?value={value}", bookingId, "COMPLETED")
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Could not complete booking " + bookingId);
        } catch (ResourceAccessException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "booking-service is not running");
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
