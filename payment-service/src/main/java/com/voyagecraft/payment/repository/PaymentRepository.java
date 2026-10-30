package com.voyagecraft.payment.repository;

import com.voyagecraft.payment.model.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    List<Payment> findByBookingRef(String bookingRef);

    List<Payment> findByUsername(String username);
}
