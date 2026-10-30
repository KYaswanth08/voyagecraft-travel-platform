package com.voyagecraft.booking.client;

import com.voyagecraft.booking.dto.PaymentDto;
import com.voyagecraft.booking.dto.PaymentRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "payment-service")
public interface PaymentClient {

    @PostMapping("/api/payments/process")
    PaymentDto process(@RequestBody PaymentRequest request);

    @PostMapping("/api/payments/{id}/refund")
    PaymentDto refund(@PathVariable("id") Long id);
}
