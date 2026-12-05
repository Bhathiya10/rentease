package com.rentease.booking.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

// The part of a vehicle that booking-service needs from vehicle-service
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class VehicleDto {

    private Long id;
    private String make;
    private String model;
    private Double pricePerDay;
    private boolean available;
}
