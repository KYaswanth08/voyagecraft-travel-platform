package com.voyagecraft.payment.controller;

import com.voyagecraft.payment.dto.PaymentRequest;
import com.voyagecraft.payment.model.Payment;
import com.voyagecraft.payment.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService service;

    public PaymentController(PaymentService service) {
        this.service = service;
    }

    /** Always 200: the body's status says SUCCESS or FAILED, like a real payment gateway. */
    @PostMapping("/process")
    public Payment process(@Valid @RequestBody PaymentRequest request) {
        return service.process(request);
    }

    @PostMapping("/{id}/refund")
    public Payment refund(@PathVariable Long id) {
        return service.refund(id);
    }

    @GetMapping("/{id}")
    public Payment get(@PathVariable Long id) {
        return service.findById(id);
    }

    @GetMapping("/booking/{bookingRef}")
    public List<Payment> byBooking(@PathVariable String bookingRef) {
        return service.findByBooking(bookingRef);
    }

    /** Travelers see their own payments; admins see all. */
    @GetMapping
    public List<Payment> list(@RequestHeader(value = "X-User-Name", required = false) String username,
                              @RequestHeader(value = "X-User-Role", required = false) String role) {
        return service.findAll("ADMIN".equals(role) ? null : username);
    }
}
