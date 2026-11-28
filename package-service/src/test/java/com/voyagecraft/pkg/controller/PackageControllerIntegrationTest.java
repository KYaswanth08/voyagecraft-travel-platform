package com.voyagecraft.pkg.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "eureka.client.enabled=false")
@AutoConfigureMockMvc
class PackageControllerIntegrationTest {

    private static final String NEW_PACKAGE = """
            {"code":"%s","name":"Nordic Lights","destinations":"Oslo, Tromso, Helsinki","vendor":"Aurora Co",
             "durationDays":6,"price":1599.00,"totalSlots":4,"startDate":"2027-01-15"}
            """;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    private long createPackage(String code) throws Exception {
        String body = mvc.perform(post("/api/packages").header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON).content(NEW_PACKAGE.formatted(code)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.availableSlots").value(4))
                .andReturn().getResponse().getContentAsString();
        JsonNode json = mapper.readTree(body);
        return json.get("id").asLong();
    }

    @Test
    void seededCatalogIsListedAndSearchable() throws Exception {
        mvc.perform(get("/api/packages"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", greaterThanOrEqualTo(5)));
        mvc.perform(get("/api/packages").param("destination", "rome"))
                .andExpect(jsonPath("$[0].name").value("European Classics"));
    }

    @Test
    void reserveUntilSoldOutThenRejectOverbooking() throws Exception {
        long id = createPackage("NORD-1");

        mvc.perform(post("/api/packages/internal/{id}/reserve", id).param("seats", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableSlots").value(1));
        mvc.perform(post("/api/packages/internal/{id}/reserve", id).param("seats", "2"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Insufficient capacity"));
        mvc.perform(post("/api/packages/internal/{id}/reserve", id).param("seats", "1"))
                .andExpect(jsonPath("$.status").value("SOLD_OUT"));
        mvc.perform(post("/api/packages/internal/{id}/release", id).param("seats", "2"))
                .andExpect(jsonPath("$.availableSlots").value(2));
    }

    @Test
    void travelersCannotManagePackages() throws Exception {
        mvc.perform(post("/api/packages").header("X-User-Role", "TRAVELER")
                        .contentType(MediaType.APPLICATION_JSON).content(NEW_PACKAGE.formatted("NORD-2")))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/packages/1"))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidPackageIsBadRequest() throws Exception {
        mvc.perform(post("/api/packages").header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"\",\"totalSlots\":0}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void homePageDescribesTheService() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                        .string(org.hamcrest.Matchers.containsString("package-service")));
    }

    @Test
    void missingPackageIs404() throws Exception {
        mvc.perform(get("/api/packages/9999")).andExpect(status().isNotFound());
    }
}
