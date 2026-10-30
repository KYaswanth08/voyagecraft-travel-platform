package com.voyagecraft.booking.dto;

import java.math.BigDecimal;

public record PaymentRequest(String bookingRef, String username, BigDecimal amount, String method,
                             String cardNumber) {
}
