package com.voyagecraft.booking.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PackageDto(Long id, String code, String name, String destinations, BigDecimal price,
                         int availableSlots, int totalSlots, String status) {
}
