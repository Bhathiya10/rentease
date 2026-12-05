package com.rentease.rental.repository;

import com.rentease.rental.model.Rental;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RentalRepository extends JpaRepository<Rental, Long> {

    boolean existsByBookingId(Long bookingId);

    List<Rental> findByBookingId(Long bookingId);

    List<Rental> findByUserId(Long userId);
}
