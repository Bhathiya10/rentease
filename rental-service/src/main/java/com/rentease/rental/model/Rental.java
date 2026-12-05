package com.rentease.rental.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.LocalDate;

@Entity
public class Rental {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // These ids point to records in other services (each service has its own database)
    private Long bookingId;
    private Long userId;
    private Long vehicleId;

    private LocalDate scheduledReturnDate;
    private LocalDate actualReturnDate;
    private Long lateDays;
    private Double lateFee;

    // GOOD or NEEDS_REPAIR
    private String vehicleCondition;
    private String notes;

    // COMPLETED
    private String status;

    public Rental() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getBookingId() { return bookingId; }
    public void setBookingId(Long bookingId) { this.bookingId = bookingId; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public Long getVehicleId() { return vehicleId; }
    public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }

    public LocalDate getScheduledReturnDate() { return scheduledReturnDate; }
    public void setScheduledReturnDate(LocalDate scheduledReturnDate) { this.scheduledReturnDate = scheduledReturnDate; }

    public LocalDate getActualReturnDate() { return actualReturnDate; }
    public void setActualReturnDate(LocalDate actualReturnDate) { this.actualReturnDate = actualReturnDate; }

    public Long getLateDays() { return lateDays; }
    public void setLateDays(Long lateDays) { this.lateDays = lateDays; }

    public Double getLateFee() { return lateFee; }
    public void setLateFee(Double lateFee) { this.lateFee = lateFee; }

    public String getVehicleCondition() { return vehicleCondition; }
    public void setVehicleCondition(String vehicleCondition) { this.vehicleCondition = vehicleCondition; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
