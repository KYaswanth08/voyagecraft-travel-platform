package com.voyagecraft.payment.service;

import com.voyagecraft.payment.dto.PaymentRequest;
import com.voyagecraft.payment.model.Payment;
import com.voyagecraft.payment.repository.PaymentRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Simulated payment gateway. Rules (handy for demos and tests):
 * card numbers ending in 0000 are declined, and amounts above the configured limit are declined.
 */
@Service
public class PaymentService {

    private final PaymentRepository repository;
    private final BigDecimal maxAmount;

    public PaymentService(PaymentRepository repository,
                          @Value("${payment.max-amount:50000}") BigDecimal maxAmount) {
        this.repository = repository;
        this.maxAmount = maxAmount;
    }

    @Transactional
    public Payment process(PaymentRequest r) {
        String digits = r.cardNumber() == null ? "" : r.cardNumber().replaceAll("\\D", "");
        String masked = digits.length() >= 4 ? "**** " + digits.substring(digits.length() - 4) : null;
        Payment payment = new Payment("TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
                r.bookingRef(), r.username(), r.amount(), r.method(), masked);

        if (r.method() == Payment.Method.CARD && digits.length() < 12) {
            payment.fail("Invalid card number");
        } else if (digits.endsWith("0000")) {
            payment.fail("Card declined by issuer");
        } else if (r.amount().compareTo(maxAmount) > 0) {
            payment.fail("Amount exceeds transaction limit of " + maxAmount);
        } else {
            payment.succeed();
        }
        return repository.save(payment);
    }

    @Transactional
    public Payment refund(Long id) {
        Payment payment = findById(id);
        try {
            payment.refund();
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage());
        }
        return payment;
    }

    @Transactional(readOnly = true)
    public Payment findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found: " + id));
    }

    @Transactional(readOnly = true)
    public List<Payment> findByBooking(String bookingRef) {
        return repository.findByBookingRef(bookingRef);
    }

    @Transactional(readOnly = true)
    public List<Payment> findAll(String username) {
        return username == null ? repository.findAll() : repository.findByUsername(username);
    }
}
