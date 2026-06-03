package com.ticketing.dto.response;

import com.ticketing.entity.*;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class Responses {

    public record TokenResponse(String accessToken, String refreshToken, String tokenType, long expiresIn) {
        public static TokenResponse of(String access, String refresh, long expiresIn) {
            return new TokenResponse(access, refresh, "Bearer", expiresIn);
        }
    }

    public record UserResponse(UUID id, String email, String roles, Instant createdAt) {
        public static UserResponse from(User u) {
            return new UserResponse(u.getId(), u.getEmail(), u.getRoles(), u.getCreatedAt());
        }
    }

    public record EventResponse(
            UUID id, UUID ownerId, String title, String venue,
            Instant startsAt, Instant endsAt, int capacity,
            boolean published, long version, Instant createdAt
    ) {
        public static EventResponse from(Event e) {
            return new EventResponse(e.getId(), e.getOwnerId(), e.getTitle(), e.getVenue(),
                    e.getStartsAt(), e.getEndsAt(), e.getCapacity(),
                    e.isPublished(), e.getVersion(), e.getCreatedAt());
        }
    }

    public record ReservationResponse(UUID id, UUID eventId, UUID userId, String status, int seats, Instant createdAt) {
        public static ReservationResponse from(Reservation r) {
            return new ReservationResponse(r.getId(), r.getEventId(), r.getUserId(),
                    r.getStatus().name(), r.getSeats(), r.getCreatedAt());
        }
    }

    public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {}

    public record ErrorResponse(String error, String message, int status, Instant timestamp) {
        public static ErrorResponse of(String error, String message, int status) {
            return new ErrorResponse(error, message, status, Instant.now());
        }
    }
}
