package com.voyagecraft.booking.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PaymentDto(Long id, String transactionRef, BigDecimal amount, String status, String failureReason) {

    public boolean isSuccessful() {
        return "SUCCESS".equals(status);
    }
}
