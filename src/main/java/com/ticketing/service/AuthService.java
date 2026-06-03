package com.ticketing.service;

import com.ticketing.dto.request.Requests.AuthRequest;
import com.ticketing.dto.response.Responses.*;
import com.ticketing.entity.Role;
import com.ticketing.entity.User;
import com.ticketing.exception.Exceptions.*;
import com.ticketing.repository.UserRepository;
import com.ticketing.security.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository  userRepository;
    private final JwtService      jwtService;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.jwt.access-token-expiration}")
    private long accessExpiration;

    @Transactional
    public UserResponse register(AuthRequest.Register request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new EmailAlreadyExistsException(request.email());
        }

        User user = userRepository.save(User.builder()
                .email(request.email())
                .passwordHash(passwordEncoder.encode(request.password()))
                .roles(Role.CUSTOMER.name())
                .build());

        log.info("User registered: id={} email={} roles={}", user.getId(), user.getEmail(), user.getRoles());
        return UserResponse.from(user);
    }

    @Transactional
    public TokenResponse login(AuthRequest.Login request) {
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(InvalidCredentialsException::new);

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }

        user.setLastLoginAt(Instant.now());
        userRepository.save(user);
        log.info("User logged in: id={} email={} roles={}", user.getId(), user.getEmail(), user.getRoles());
        return issueTokens(user);
    }

    public TokenResponse refresh(AuthRequest.Refresh request) {
        String token = request.refreshToken();

        if (jwtService.isTokenNotValid(token)) {
            throw new InvalidTokenException("Refresh token is invalid or expired.");
        }
        if (!"refresh".equals(jwtService.extractType(token))) {
            throw new InvalidTokenException("Provided token is not a refresh token.");
        }

        UUID userId = UUID.fromString(jwtService.extractSubject(token));
        User user   = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        log.info("Token refreshed: id={} email={}", user.getId(), user.getEmail());
        return issueTokens(user);
    }

    private TokenResponse issueTokens(User user) {
        String access  = jwtService.generateAccessToken(user.getId(), user.getEmail(), user.getRoles());
        String refresh = jwtService.generateRefreshToken(user.getId(), user.getEmail(), user.getRoles());
        return TokenResponse.of(access, refresh, accessExpiration / 1000);
    }
}
