package com.rentease.booking.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

// The part of a vehicle that booking-service needs from vehicle-service
@JsonIgnoreProperties(ignoreUnknown = true)
public class VehicleDto {

    private Long id;
    private String make;
    private String model;
    private Double pricePerDay;
    private boolean available;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getMake() { return make; }
    public void setMake(String make) { this.make = make; }

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }

    public Double getPricePerDay() { return pricePerDay; }
    public void setPricePerDay(Double pricePerDay) { this.pricePerDay = pricePerDay; }

    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }
}
