package com.ticketing.controller;

import com.ticketing.audit.Auditable;
import com.ticketing.dto.request.Requests.AuthRequest;
import com.ticketing.dto.response.Responses.*;
import com.ticketing.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register a new user (gets CUSTOMER role)")
    @Auditable(action = "USER_REGISTER", resource = "User")
    public UserResponse register(@Valid @RequestBody AuthRequest.Register request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    @Operation(summary = "Login and receive JWT access + refresh tokens")
    @Auditable(action = "USER_LOGIN", resource = "User")
    public TokenResponse login(@Valid @RequestBody AuthRequest.Login request) {
        return authService.login(request);
    }

    @PostMapping("/refresh")
    @Operation(summary = "Exchange refresh token for new access token")
    public TokenResponse refresh(@Valid @RequestBody AuthRequest.Refresh request) {
        return authService.refresh(request);
    }
}
