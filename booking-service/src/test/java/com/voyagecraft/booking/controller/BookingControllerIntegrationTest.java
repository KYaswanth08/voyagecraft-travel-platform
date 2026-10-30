package com.voyagecraft.booking.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.voyagecraft.booking.client.PackageClient;
import com.voyagecraft.booking.client.PaymentClient;
import com.voyagecraft.booking.dto.PackageDto;
import com.voyagecraft.booking.dto.PaymentDto;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Full Spring context + H2; the remote Package and Payment services are replaced by mocks. */
@SpringBootTest(properties = "eureka.client.enabled=false")
@AutoConfigureMockMvc
class BookingControllerIntegrationTest {

    private static final String BOOK = """
            {"packageId":1,"travelers":2,"paymentMethod":"CARD","cardNumber":"4111111111111111"}
            """;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    @MockitoBean
    private PackageClient packageClient;

    @MockitoBean
    private PaymentClient paymentClient;

    @Test
    void bookViewAndCancelFlow() throws Exception {
        when(packageClient.getPackage(1L)).thenReturn(new PackageDto(1L, "EU-1", "European Classics", "Paris",
                new BigDecimal("1899.00"), 10, 20, "AVAILABLE"));
        when(paymentClient.process(any())).thenReturn(new PaymentDto(11L, "TXN-11", null, "SUCCESS", null));

        String body = mvc.perform(post("/api/bookings").header("X-User-Name", "alice")
                        .contentType(MediaType.APPLICATION_JSON).content(BOOK))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.totalAmount").value(3798.00))
                .andReturn().getResponse().getContentAsString();
        long id = mapper.readTree(body).get("id").asLong();
        verify(packageClient).reserve(1L, 2);

        mvc.perform(get("/api/bookings/my").header("X-User-Name", "alice"))
                .andExpect(jsonPath("$[0].bookingRef").exists());
        mvc.perform(get("/api/bookings/{id}", id).header("X-User-Name", "bob"))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/bookings/{id}/cancel", id).header("X-User-Name", "alice"))
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        verify(packageClient).release(1L, 2);
        verify(paymentClient).refund(11L);
    }

    @Test
    void declinedPaymentReturns402() throws Exception {
        when(packageClient.getPackage(1L)).thenReturn(new PackageDto(1L, "EU-1", "European Classics", "Paris",
                new BigDecimal("100.00"), 10, 20, "AVAILABLE"));
        when(paymentClient.process(any())).thenReturn(new PaymentDto(12L, "TXN-12", null, "FAILED", "Card declined"));

        mvc.perform(post("/api/bookings").header("X-User-Name", "alice")
                        .contentType(MediaType.APPLICATION_JSON).content(BOOK))
                .andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.status").value("PAYMENT_FAILED"));
    }

    @Test
    void unauthenticatedRequestIsRejected() throws Exception {
        mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content(BOOK))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void onlyAdminsListAllBookings() throws Exception {
        mvc.perform(get("/api/bookings").header("X-User-Role", "TRAVELER")).andExpect(status().isForbidden());
        mvc.perform(get("/api/bookings").header("X-User-Role", "ADMIN")).andExpect(status().isOk());
    }

    @Test
    void tooManyTravelersIsBadRequest() throws Exception {
        mvc.perform(post("/api/bookings").header("X-User-Name", "alice").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"packageId\":1,\"travelers\":50,\"paymentMethod\":\"UPI\"}"))
                .andExpect(status().isBadRequest());
    }
}
