package com.voyagecraft.pkg.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PackageRequest(
        @NotBlank String code,
        @NotBlank String name,
        @NotBlank String destinations,
        String vendor,
        @Min(1) int durationDays,
        @NotNull @DecimalMin("0.01") BigDecimal price,
        @Min(1) int totalSlots,
        LocalDate startDate) {
}
