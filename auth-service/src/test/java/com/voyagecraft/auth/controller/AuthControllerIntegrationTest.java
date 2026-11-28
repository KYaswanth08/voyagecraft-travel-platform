package com.voyagecraft.auth.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "eureka.client.enabled=false")
@AutoConfigureMockMvc
class AuthControllerIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void registerThenLoginReturnsJwt() throws Exception {
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                        {"username":"ravi","password":"secret123","fullName":"Ravi Kumar","email":"ravi@mail.com"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("TRAVELER"))
                .andExpect(jsonPath("$.token", notNullValue()));

        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                        {"username":"ravi","password":"secret123"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("ravi"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"));
    }

    @Test
    void duplicateUsernameIsRejected() throws Exception {
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                        {"username":"traveler","password":"secret123","fullName":"Copy","email":"c@mail.com"}
                        """))
                .andExpect(status().isConflict());
    }

    @Test
    void wrongPasswordIsUnauthorized() throws Exception {
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                        {"username":"admin","password":"wrong"}
                        """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void invalidRegistrationPayloadIsBadRequest() throws Exception {
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                        {"username":"x","password":"1","fullName":"","email":"not-an-email"}
                        """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void homePageDescribesTheService() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                        .string(org.hamcrest.Matchers.containsString("auth-service")));
    }

    @Test
    void validateEndpointReportsGarbageTokenInvalid() throws Exception {
        mvc.perform(get("/auth/validate").param("token", "garbage"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(false));
    }

    @Test
    void validateWithoutTokenAnswersInvalidInsteadOfError() throws Exception {
        mvc.perform(get("/auth/validate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(false));
    }
}
