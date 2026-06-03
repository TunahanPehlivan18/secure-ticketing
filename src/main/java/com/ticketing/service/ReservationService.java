package com.ticketing.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ticketing.dto.request.Requests.ReservationRequest;
import com.ticketing.dto.response.Responses.*;
import com.ticketing.entity.*;
import com.ticketing.exception.Exceptions.*;
import com.ticketing.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final EventRepository       eventRepository;
    private final UserRepository        userRepository;
    private final IdempotencyService    idempotencyService;
    private final ObjectMapper          objectMapper;

    @Transactional
    public ResponseEntity<ReservationResponse> createReservation(
            UUID eventId, ReservationRequest request, UUID userId, String idempotencyKey)
            throws JsonProcessingException {

        String endpoint    = "/api/events/" + eventId + "/reservations";
        String requestBody = objectMapper.writeValueAsString(request);

        Optional<IdempotencyKey> existing = idempotencyService.findExisting(idempotencyKey, endpoint, userId);
        if (existing.isPresent()) {
            idempotencyService.validateRequestHash(existing.get(), requestBody);
            log.info("Idempotent response returned: key={} eventId={} userId={}", idempotencyKey, eventId, userId);
            ReservationResponse cached = objectMapper.readValue(existing.get().getResponseBody(), ReservationResponse.class);
            return ResponseEntity.status(existing.get().getResponseStatus()).body(cached);
        }

        IdempotencyKey ik = idempotencyService.createProcessing(idempotencyKey, endpoint, userId, requestBody);

        try {
            ReservationResponse response = doCreateReservation(eventId, request, userId);
            idempotencyService.markCompleted(ik, objectMapper.writeValueAsString(response), 201);
            return ResponseEntity.status(201).body(response);
        } catch (Exception e) {
            idempotencyService.markCompleted(ik, "{\"error\":\"" + e.getMessage() + "\"}", 409);
            throw e;
        }
    }

    private ReservationResponse doCreateReservation(UUID eventId, ReservationRequest request, UUID userId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event", eventId));

        if (!event.isPublished()) throw new EventNotPublishedException();

        int reserved  = reservationRepository.sumReservedSeats(eventId);
        int available = event.getCapacity() - reserved;

        if (request.seats() > available) throw new OversellException(request.seats(), available);

        eventRepository.save(event);

        Reservation reservation = reservationRepository.save(Reservation.builder()
                .eventId(eventId)
                .userId(userId)
                .seats(request.seats())
                .status(ReservationStatus.PENDING)
                .build());

        log.info("Reservation created: id={} eventId={} userId={} seats={}",
                reservation.getId(), eventId, userId, request.seats());
        return ReservationResponse.from(reservation);
    }

    @Transactional
    public ReservationResponse confirmReservation(UUID reservationId, UUID callerId) {
        Reservation reservation = findById(reservationId);
        assertOwnerOrAdmin(reservation, callerId);

        if (reservation.getStatus() != ReservationStatus.PENDING) {
            throw new InvalidReservationStateException(
                    "Only PENDING reservations can be confirmed. Current: " + reservation.getStatus());
        }

        reservation.setStatus(ReservationStatus.CONFIRMED);
        reservationRepository.save(reservation);
        log.info("Reservation confirmed: id={} eventId={} userId={} seats={}",
                reservationId, reservation.getEventId(), reservation.getUserId(), reservation.getSeats());
        return ReservationResponse.from(reservation);
    }

    @Transactional
    public ReservationResponse cancelReservation(UUID reservationId, UUID callerId) {
        Reservation reservation = findById(reservationId);
        assertOwnerOrAdmin(reservation, callerId);

        if (reservation.getStatus() == ReservationStatus.CANCELLED) {
            throw new InvalidReservationStateException("Reservation is already cancelled.");
        }

        reservation.setStatus(ReservationStatus.CANCELLED);
        reservationRepository.save(reservation);
        log.info("Reservation cancelled: id={} eventId={} userId={} seats={}",
                reservationId, reservation.getEventId(), reservation.getUserId(), reservation.getSeats());
        return ReservationResponse.from(reservation);
    }

    private Reservation findById(UUID id) {
        return reservationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation", id));
    }

    private void assertOwnerOrAdmin(Reservation reservation, UUID callerId) {
        if (reservation.getUserId().equals(callerId)) return;

        User caller = userRepository.findById(callerId)
                .orElseThrow(() -> new ResourceNotFoundException("User", callerId));

        if (!caller.getRoleSet().contains(Role.ADMIN)) {
            throw new com.ticketing.exception.Exceptions.AccessDeniedException();
        }
    }
}
