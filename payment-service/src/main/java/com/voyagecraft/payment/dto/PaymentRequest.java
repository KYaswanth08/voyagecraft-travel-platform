package com.voyagecraft.payment.dto;

import com.voyagecraft.payment.model.Payment;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record PaymentRequest(
        @NotBlank String bookingRef,
        String username,
        @NotNull @DecimalMin("0.01") BigDecimal amount,
        @NotNull Payment.Method method,
        String cardNumber) {
}
