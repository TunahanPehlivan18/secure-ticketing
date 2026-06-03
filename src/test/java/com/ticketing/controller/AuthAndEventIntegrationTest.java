package com.ticketing.controller;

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
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class AuthAndEventIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    private String organizerToken;
    private String customerToken;

    @BeforeEach
    void setup() throws Exception {
        organizerToken = loginAndGetToken("organizer@ticketing.com", "Organizer123!");
        customerToken  = loginAndGetToken("customer@ticketing.com",  "Customer123!");
    }

    @Test
    @DisplayName("register: new user gets CUSTOMER role")
    void register_success() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        new AuthRequest.Register("newuser@test.com", "Pass1!abc"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("newuser@test.com"))
                .andExpect(jsonPath("$.roles").value("CUSTOMER"));
    }

    @Test
    @DisplayName("register: duplicate email returns 409")
    void register_duplicateEmail_returns409() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        new AuthRequest.Register("admin@ticketing.com", "Pass1!abc"))))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("login: returns access and refresh tokens")
    void login_success() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        new AuthRequest.Login("admin@ticketing.com", "Admin123!"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"));
    }

    @Test
    @DisplayName("createEvent: ORGANIZER creates draft event")
    void createEvent_asOrganizer() throws Exception {
        mockMvc.perform(post("/api/events")
                .header("Authorization", "Bearer " + organizerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new EventRequest.Create(
                        "Rock Night", "Istanbul Arena",
                        Instant.now().plus(7, ChronoUnit.DAYS),
                        Instant.now().plus(8, ChronoUnit.DAYS), 500))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Rock Night"))
                .andExpect(jsonPath("$.published").value(false));
    }

    @Test
    @DisplayName("createEvent: CUSTOMER gets 403")
    void createEvent_asCustomer_returns403() throws Exception {
        mockMvc.perform(post("/api/events")
                .header("Authorization", "Bearer " + customerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new EventRequest.Create(
                        "Hack Night", "Venue",
                        Instant.now().plus(1, ChronoUnit.DAYS),
                        Instant.now().plus(2, ChronoUnit.DAYS), 100))))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("publishEvent: draft transitions to published=true")
    void publishEvent_success() throws Exception {
        MvcResult create = mockMvc.perform(post("/api/events")
                .header("Authorization", "Bearer " + organizerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new EventRequest.Create(
                        "Jazz Night", "Venue X",
                        Instant.now().plus(3, ChronoUnit.DAYS),
                        Instant.now().plus(4, ChronoUnit.DAYS), 200))))
                .andExpect(status().isCreated()).andReturn();

        String eventId = objectMapper.readTree(create.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(post("/api/events/" + eventId + "/publish")
                .header("Authorization", "Bearer " + organizerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.published").value(true));
    }

    @Test
    @DisplayName("createReservation: missing Idempotency-Key returns 400")
    void createReservation_missingKey_returns400() throws Exception {
        MvcResult create = mockMvc.perform(post("/api/events")
                .header("Authorization", "Bearer " + organizerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new EventRequest.Create(
                        "Event", "Venue",
                        Instant.now().plus(1, ChronoUnit.DAYS),
                        Instant.now().plus(2, ChronoUnit.DAYS), 100))))
                .andReturn();
        String eventId = objectMapper.readTree(create.getResponse().getContentAsString()).get("id").asText();
        mockMvc.perform(post("/api/events/" + eventId + "/publish")
                .header("Authorization", "Bearer " + organizerToken));

        mockMvc.perform(post("/api/events/" + eventId + "/reservations")
                .header("Authorization", "Bearer " + customerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new ReservationRequest(1))))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("listPublicEvents: accessible without auth")
    void listPublicEvents_noAuth() throws Exception {
        mockMvc.perform(get("/api/events/public"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new AuthRequest.Login(email, password))))
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("accessToken").asText();
    }
}
