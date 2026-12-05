package com.rentease.booking.model;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import lombok.Data;

@Data
public class BookingRequest {

    @NotNull(message = "userId is required")
    private Long userId;

    @NotNull(message = "vehicleId is required")
    private Long vehicleId;

    @NotNull(message = "startDate is required (format yyyy-MM-dd)")
    private LocalDate startDate;

    @NotNull(message = "endDate is required (format yyyy-MM-dd)")
    private LocalDate endDate;
}
