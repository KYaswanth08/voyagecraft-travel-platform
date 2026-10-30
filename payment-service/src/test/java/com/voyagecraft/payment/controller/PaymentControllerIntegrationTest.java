package com.voyagecraft.payment.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "eureka.client.enabled=false")
@AutoConfigureMockMvc
class PaymentControllerIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    @Test
    void processThenRefundThenLookupByBooking() throws Exception {
        String body = mvc.perform(post("/api/payments/process").contentType(MediaType.APPLICATION_JSON).content("""
                        {"bookingRef":"BK-IT-1","username":"alice","amount":1899.00,"method":"CARD",
                         "cardNumber":"4242424242424242"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.maskedCard").value("**** 4242"))
                .andReturn().getResponse().getContentAsString();
        long id = mapper.readTree(body).get("id").asLong();

        mvc.perform(post("/api/payments/{id}/refund", id))
                .andExpect(jsonPath("$.status").value("REFUNDED"));
        mvc.perform(post("/api/payments/{id}/refund", id))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/payments/booking/BK-IT-1"))
                .andExpect(jsonPath("$[0].transactionRef").exists());
    }

    @Test
    void declinedCardReturnsFailedStatus() throws Exception {
        mvc.perform(post("/api/payments/process").contentType(MediaType.APPLICATION_JSON).content("""
                        {"bookingRef":"BK-IT-2","amount":50,"method":"CARD","cardNumber":"4000000000000000"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FAILED"));
    }

    @Test
    void missingAmountIsBadRequest() throws Exception {
        mvc.perform(post("/api/payments/process").contentType(MediaType.APPLICATION_JSON).content("""
                        {"bookingRef":"BK-IT-3","method":"UPI"}
                        """))
                .andExpect(status().isBadRequest());
    }
}
