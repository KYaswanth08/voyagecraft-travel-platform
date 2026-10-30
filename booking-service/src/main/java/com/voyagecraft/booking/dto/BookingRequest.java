package com.voyagecraft.booking.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record BookingRequest(
        @NotNull Long packageId,
        @Min(1) @Max(10) int travelers,
        @NotBlank String paymentMethod,
        String cardNumber,
        String contactEmail) {
}
