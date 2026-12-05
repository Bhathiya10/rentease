package com.rentease.rental.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

// The part of a vehicle that rental-service needs from vehicle-service
@JsonIgnoreProperties(ignoreUnknown = true)
public class VehicleDto {

    private Long id;
    private Double pricePerDay;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Double getPricePerDay() { return pricePerDay; }
    public void setPricePerDay(Double pricePerDay) { this.pricePerDay = pricePerDay; }
}
