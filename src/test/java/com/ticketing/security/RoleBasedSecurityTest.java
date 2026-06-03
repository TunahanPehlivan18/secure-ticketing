package com.ticketing.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ticketing.dto.request.Requests.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class RoleBasedSecurityTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    @Test
    @DisplayName("Unauthenticated request returns 403")
    void unauthenticated_returns403() throws Exception {
        mockMvc.perform(post("/api/events").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("CUSTOMER cannot create events — returns 403")
    void customer_cannotCreateEvent() throws Exception {
        String token = loginAndGetToken("customer@ticketing.com", "Customer123!");

        mockMvc.perform(post("/api/events")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new EventRequest.Create(
                        "Test", "Venue",
                        Instant.now().plus(1, ChronoUnit.DAYS),
                        Instant.now().plus(2, ChronoUnit.DAYS), 100))))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("ORGANIZER cannot access ADMIN actuator — returns 403")
    void organizer_cannotAccessActuator() throws Exception {
        String token = loginAndGetToken("organizer@ticketing.com", "Organizer123!");

        mockMvc.perform(get("/actuator/metrics").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Invalid JWT returns 403")
    void invalidJwt_returns403() throws Exception {
        mockMvc.perform(get("/api/events").header("Authorization", "Bearer invalid.jwt.token"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Tampered token is rejected — returns 403")
    void tamperedToken_returns403() throws Exception {
        String token    = loginAndGetToken("customer@ticketing.com", "Customer123!");
        String tampered = token.substring(0, token.length() - 5) + "XXXXX";

        mockMvc.perform(get("/api/events").header("Authorization", "Bearer " + tampered))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("ORGANIZER can create event — returns 201")
    void organizer_canCreateEvent() throws Exception {
        String token = loginAndGetToken("organizer@ticketing.com", "Organizer123!");

        mockMvc.perform(post("/api/events")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new EventRequest.Create(
                        "Security Test Event", "Hall B",
                        Instant.now().plus(5, ChronoUnit.DAYS),
                        Instant.now().plus(6, ChronoUnit.DAYS), 300))))
                .andExpect(status().isCreated());
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new AuthRequest.Login(email, password))))
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("accessToken").asText();
    }
}
