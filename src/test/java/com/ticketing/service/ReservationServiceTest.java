package com.ticketing.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ticketing.dto.request.Requests.ReservationRequest;
import com.ticketing.entity.*;
import com.ticketing.exception.Exceptions.*;
import com.ticketing.repository.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {

    @Mock ReservationRepository reservationRepository;
    @Mock EventRepository       eventRepository;
    @Mock UserRepository        userRepository;
    @Mock IdempotencyService    idempotencyService;
    @Mock ObjectMapper          objectMapper;

    @InjectMocks ReservationService reservationService;

    private UUID eventId;
    private UUID userId;

    @BeforeEach
    void setup() {
        eventId = UUID.randomUUID();
        userId  = UUID.randomUUID();
    }

    @Test
    @DisplayName("confirm: PENDING → CONFIRMED")
    void confirm_pending_success() {
        Reservation r = reservationWithStatus(ReservationStatus.PENDING, 5);
        when(reservationRepository.findById(r.getId())).thenReturn(Optional.of(r));
        when(reservationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        assertThat(reservationService.confirmReservation(r.getId(), userId).status())
                .isEqualTo("CONFIRMED");
    }

    @Test
    @DisplayName("confirm: already CONFIRMED throws InvalidReservationStateException")
    void confirm_alreadyConfirmed_throws() {
        Reservation r = reservationWithStatus(ReservationStatus.CONFIRMED, 3);
        when(reservationRepository.findById(r.getId())).thenReturn(Optional.of(r));

        assertThatThrownBy(() -> reservationService.confirmReservation(r.getId(), userId))
                .isInstanceOf(InvalidReservationStateException.class);
    }

    @Test
    @DisplayName("cancel: CONFIRMED → CANCELLED")
    void cancel_confirmed_success() {
        Reservation r = reservationWithStatus(ReservationStatus.CONFIRMED, 3);
        when(reservationRepository.findById(r.getId())).thenReturn(Optional.of(r));
        when(reservationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        assertThat(reservationService.cancelReservation(r.getId(), userId).status())
                .isEqualTo("CANCELLED");
    }

    @Test
    @DisplayName("cancel: already CANCELLED throws InvalidReservationStateException")
    void cancel_alreadyCancelled_throws() {
        Reservation r = reservationWithStatus(ReservationStatus.CANCELLED, 3);
        when(reservationRepository.findById(r.getId())).thenReturn(Optional.of(r));

        assertThatThrownBy(() -> reservationService.cancelReservation(r.getId(), userId))
                .isInstanceOf(InvalidReservationStateException.class);
    }

    @Test
    @DisplayName("cancel: non-owner non-admin throws AccessDeniedException")
    void cancel_notOwner_throws() {
        UUID otherUserId = UUID.randomUUID();
        Reservation r    = reservationWithStatus(ReservationStatus.PENDING, 2);
        when(reservationRepository.findById(r.getId())).thenReturn(Optional.of(r));
        when(userRepository.findById(otherUserId)).thenReturn(Optional.of(
                User.builder().id(otherUserId).roles("CUSTOMER").build()));

        assertThatThrownBy(() -> reservationService.cancelReservation(r.getId(), otherUserId))
                .isInstanceOf(com.ticketing.exception.Exceptions.AccessDeniedException.class);
    }

    private Reservation reservationWithStatus(ReservationStatus status, int seats) {
        return Reservation.builder()
                .id(UUID.randomUUID())
                .eventId(eventId)
                .userId(userId)
                .status(status)
                .seats(seats)
                .build();
    }
}
