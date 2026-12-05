package com.rentease.payment.controller;

import com.rentease.payment.model.BookingDto;
import com.rentease.payment.model.LateFeeRequest;
import com.rentease.payment.model.Payment;
import com.rentease.payment.model.PaymentRequest;
import com.rentease.payment.repository.PaymentRepository;
import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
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
@RequestMapping("/api/payments")
public class PaymentController {

    private static final Logger log = LoggerFactory.getLogger(PaymentController.class);

    private final PaymentRepository repository;
    private final RestClient restClient = RestClient.create();
    private final String bookingServiceUrl;

    public PaymentController(PaymentRepository repository,
                             @Value("${booking.service.url}") String bookingServiceUrl) {
        this.repository = repository;
        this.bookingServiceUrl = bookingServiceUrl;
    }

    // The customer pays for a booking (steps 4 to 9 of scenario 04)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Payment pay(@Valid @RequestBody PaymentRequest request) {
        // 1. Ask booking-service for the booking and check it can be paid
        BookingDto booking = getBooking(request.getBookingId());
        if ("CONFIRMED".equals(booking.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Booking " + booking.getId() + " is already paid");
        }
        if (!"PENDING".equals(booking.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Booking " + booking.getId() + " is " + booking.getStatus() + " and cannot be paid");
        }

        // 2. Create the payment record
        Payment payment = new Payment();
        payment.setBookingId(booking.getId());
        payment.setUserId(booking.getUserId());
        payment.setAmount(booking.getTotalCost());
        payment.setType("BOOKING");
        payment.setMethod(request.getMethod());
        String card = request.getCardNumber();
        payment.setCardLast4(card.substring(card.length() - 4));
        payment.setTransactionRef(newReference());
        payment.setCreatedAt(LocalDateTime.now());

        // 3. Simulated payment gateway: a card number ending in 0000 is declined, all others are approved
        boolean approved = !card.endsWith("0000");

        if (approved) {
            payment.setStatus("SUCCESS");
            payment.setMessage("Payment approved");
            // 4. Tell booking-service to confirm the booking (before saving, so nothing is saved if this fails)
            confirmBooking(booking.getId());
        } else {
            payment.setStatus("FAILED");
            payment.setMessage("Card declined by the payment gateway. Please retry with another card.");
        }

        Payment saved = repository.save(payment);

        // 5. Notification (simulated: printed in the console)
        if (approved) {
            log.info("NOTIFICATION to user {}: payment {} of {} received for booking {}. Booking confirmed.",
                    saved.getUserId(), saved.getTransactionRef(), saved.getAmount(), saved.getBookingId());
        } else {
            log.info("NOTIFICATION to user {}: payment failed for booking {}. You can retry or cancel.",
                    saved.getUserId(), saved.getBookingId());
        }
        return saved;
    }

    // Called by rental-service when a vehicle is returned late (step 7 of scenario 05).
    // The fee is charged to the customer's account and always succeeds in this simple version.
    @PostMapping("/late-fee")
    @ResponseStatus(HttpStatus.CREATED)
    public Payment chargeLateFee(@Valid @RequestBody LateFeeRequest request) {
        BookingDto booking = getBooking(request.getBookingId());

        Payment payment = new Payment();
        payment.setBookingId(booking.getId());
        payment.setUserId(booking.getUserId());
        payment.setAmount(request.getAmount());
        payment.setType("LATE_FEE");
        payment.setMethod("ACCOUNT");
        payment.setStatus("SUCCESS");
        payment.setTransactionRef(newReference());
        payment.setMessage("Late fee charged to the customer's account");
        payment.setCreatedAt(LocalDateTime.now());

        Payment saved = repository.save(payment);
        log.info("NOTIFICATION to user {}: late fee of {} charged for booking {}.",
                saved.getUserId(), saved.getAmount(), saved.getBookingId());
        return saved;
    }

    // List payments. Optional filters: ?userId=1 or ?bookingId=1
    @GetMapping
    public List<Payment> getAll(@RequestParam(required = false) Long userId,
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
    public Payment getOne(@PathVariable Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment " + id + " not found"));
    }

    private String newReference() {
        return "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    // ---- calls to booking-service (REST) ----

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

    private void confirmBooking(Long bookingId) {
        try {
            restClient.put()
                    .uri(bookingServiceUrl + "/api/bookings/{id}/status?value={value}", bookingId, "CONFIRMED")
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Could not confirm booking " + bookingId);
        } catch (ResourceAccessException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "booking-service is not running");
        }
    }
}
