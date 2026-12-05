package com.rentease.booking.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "bookings")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // These ids point to records in other services (each service has its own database)
    private Long userId;
    private Long vehicleId;

    private LocalDate startDate;
    private LocalDate endDate;

    private Double totalCost;

    // CONFIRMED or CANCELLED
    private String status;
}
