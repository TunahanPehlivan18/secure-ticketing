package com.ticketing.controller;

import com.ticketing.audit.Auditable;
import com.ticketing.dto.request.Requests.ReservationRequest;
import com.ticketing.dto.response.Responses.*;
import com.ticketing.service.ReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer Authentication")
@Tag(name = "Reservations")
public class ReservationController {

    private final ReservationService reservationService;

    @PostMapping("/api/events/{eventId}/reservations")
    @Operation(
        summary = "Create a PENDING reservation (CUSTOMER)",
        parameters = @Parameter(
            name = "Idempotency-Key",
            required = true,
            description = "Client-generated UUID. Same key + same body = cached response."
        )
    )
    @Auditable(action = "RESERVATION_CREATE", resource = "Reservation")
    public ResponseEntity<ReservationResponse> createReservation(
            @PathVariable UUID eventId,
            @Valid @RequestBody ReservationRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @AuthenticationPrincipal String callerId) throws Exception {

        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return ResponseEntity.badRequest().build();
        }

        return reservationService.createReservation(
                eventId, request, UUID.fromString(callerId), idempotencyKey);
    }

    @PostMapping("/api/reservations/{id}/confirm")
    @Operation(summary = "Confirm a PENDING reservation (owner or ADMIN)")
    @Auditable(action = "RESERVATION_CONFIRM", resource = "Reservation")
    public ReservationResponse confirmReservation(
            @PathVariable UUID id,
            @AuthenticationPrincipal String callerId) {
        return reservationService.confirmReservation(id, UUID.fromString(callerId));
    }

    @PostMapping("/api/reservations/{id}/cancel")
    @Operation(summary = "Cancel a reservation (owner or ADMIN)")
    @Auditable(action = "RESERVATION_CANCEL", resource = "Reservation")
    public ReservationResponse cancelReservation(
            @PathVariable UUID id,
            @AuthenticationPrincipal String callerId) {
        return reservationService.cancelReservation(id, UUID.fromString(callerId));
    }
}
