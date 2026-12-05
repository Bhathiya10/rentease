package com.rentease.rental.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.time.LocalDate;

public class ReturnRequest {

    @NotNull(message = "bookingId is required")
    private Long bookingId;

    @NotNull(message = "actualReturnDate is required (format yyyy-MM-dd)")
    private LocalDate actualReturnDate;

    @NotBlank(message = "vehicleCondition is required")
    @Pattern(regexp = "GOOD|NEEDS_REPAIR", message = "vehicleCondition must be GOOD or NEEDS_REPAIR")
    private String vehicleCondition;

    private String notes;

    public Long getBookingId() { return bookingId; }
    public void setBookingId(Long bookingId) { this.bookingId = bookingId; }

    public LocalDate getActualReturnDate() { return actualReturnDate; }
    public void setActualReturnDate(LocalDate actualReturnDate) { this.actualReturnDate = actualReturnDate; }

    public String getVehicleCondition() { return vehicleCondition; }
    public void setVehicleCondition(String vehicleCondition) { this.vehicleCondition = vehicleCondition; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
