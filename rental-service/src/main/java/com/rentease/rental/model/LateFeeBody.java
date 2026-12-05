package com.rentease.rental.model;

// The request that rental-service sends to payment-service to charge a late fee
public class LateFeeBody {

    private Long bookingId;
    private Double amount;

    public LateFeeBody(Long bookingId, Double amount) {
        this.bookingId = bookingId;
        this.amount = amount;
    }

    public Long getBookingId() { return bookingId; }
    public Double getAmount() { return amount; }
}
