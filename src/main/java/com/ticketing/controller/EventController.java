package com.ticketing.controller;

import com.ticketing.audit.Auditable;
import com.ticketing.dto.request.Requests.EventRequest;
import com.ticketing.dto.response.Responses.*;
import com.ticketing.service.EventService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer Authentication")
@Tag(name = "Events")
public class EventController {

    private final EventService eventService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a draft event (ORGANIZER/ADMIN)")
    @Auditable(action = "EVENT_CREATE", resource = "Event")
    public EventResponse createEvent(
            @Valid @RequestBody EventRequest.Create request,
            @AuthenticationPrincipal String callerId) {
        return eventService.createEvent(request, UUID.fromString(callerId));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an event (owner or ADMIN)")
    @Auditable(action = "EVENT_UPDATE", resource = "Event")
    public EventResponse updateEvent(
            @PathVariable UUID id,
            @Valid @RequestBody EventRequest.Update request,
            @AuthenticationPrincipal String callerId) {
        return eventService.updateEvent(id, request, UUID.fromString(callerId));
    }

    @PostMapping("/{id}/publish")
    @Operation(summary = "Publish a draft event (owner or ADMIN)")
    @Auditable(action = "EVENT_PUBLISH", resource = "Event")
    public EventResponse publishEvent(
            @PathVariable UUID id,
            @AuthenticationPrincipal String callerId) {
        return eventService.publishEvent(id, UUID.fromString(callerId));
    }

    @GetMapping
    @Operation(summary = "List events with optional owner filter (ORGANIZER/ADMIN)")
    public List<EventResponse> listEvents(@RequestParam(required = false) UUID ownerId) {
        return eventService.listEvents(ownerId);
    }

    @GetMapping("/public")
    @Operation(summary = "List published events with filtering (public)")
    public PageResponse<EventResponse> listPublicEvents(
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size) {
        return eventService.listPublicEvents(from, to, q, page, size);
    }
}
