package com.rentease.payment.model;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

// Sent by rental-service when a vehicle is returned late
public class LateFeeRequest {

    @NotNull(message = "bookingId is required")
    private Long bookingId;

    @NotNull(message = "amount is required")
    @Positive(message = "amount must be greater than 0")
    private Double amount;

    public Long getBookingId() { return bookingId; }
    public void setBookingId(Long bookingId) { this.bookingId = bookingId; }

    public Double getAmount() { return amount; }
    public void setAmount(Double amount) { this.amount = amount; }
}
