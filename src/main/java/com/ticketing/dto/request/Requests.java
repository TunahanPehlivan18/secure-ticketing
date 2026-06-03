package com.ticketing.dto.request;

import jakarta.validation.constraints.*;
import java.time.Instant;

public class Requests {

    public sealed interface AuthRequest permits AuthRequest.Register, AuthRequest.Login, AuthRequest.Refresh {

        record Register(
                @NotBlank @Email String email,
                @NotBlank @Size(min = 8, max = 100)
                @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&]).+$",
                        message = "Password must contain uppercase, lowercase, digit and special character")
                String password
        ) implements AuthRequest {}

        record Login(
                @NotBlank @Email String email,
                @NotBlank String password
        ) implements AuthRequest {}

        record Refresh(
                @NotBlank String refreshToken
        ) implements AuthRequest {}
    }

    public sealed interface EventRequest permits EventRequest.Create, EventRequest.Update {

        record Create(
                @NotBlank @Size(max = 255) String title,
                @NotBlank @Size(max = 500) String venue,
                @NotNull Instant startsAt,
                @NotNull Instant endsAt,
                @Min(1) @Max(100000) int capacity
        ) implements EventRequest {}

        record Update(
                @Size(max = 255) String title,
                @Size(max = 500) String venue,
                Instant startsAt,
                Instant endsAt,
                @Min(1) @Max(100000) Integer capacity
        ) implements EventRequest {}
    }

    public record ReservationRequest(
            @Min(1) @Max(20) int seats
    ) {}
}
