package com.rentease.payment.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

// The part of a booking that payment-service needs from booking-service
@JsonIgnoreProperties(ignoreUnknown = true)
public class BookingDto {

    private Long id;
    private Long userId;
    private Double totalCost;
    private String status;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public Double getTotalCost() { return totalCost; }
    public void setTotalCost(Double totalCost) { this.totalCost = totalCost; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
