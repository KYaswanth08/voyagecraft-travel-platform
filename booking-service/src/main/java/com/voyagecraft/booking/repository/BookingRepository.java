package com.voyagecraft.booking.repository;

import com.voyagecraft.booking.model.Booking;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByUsernameOrderByCreatedAtDesc(String username);
}
