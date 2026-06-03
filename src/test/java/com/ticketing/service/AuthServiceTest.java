package com.ticketing.service;

import com.ticketing.dto.request.Requests.AuthRequest;
import com.ticketing.entity.User;
import com.ticketing.exception.Exceptions.*;
import com.ticketing.repository.UserRepository;
import com.ticketing.security.JwtService;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock UserRepository  userRepository;
    @Mock JwtService      jwtService;
    @Mock PasswordEncoder passwordEncoder;

    @InjectMocks AuthService authService;

    @BeforeEach
    void setup() {
        ReflectionTestUtils.setField(authService, "accessExpiration", 900000L);
    }

    @Test
    @DisplayName("register: new user gets CUSTOMER role")
    void register_success() {
        when(userRepository.existsByEmail("new@test.com")).thenReturn(false);
        when(passwordEncoder.encode("Pass1!abc")).thenReturn("hashed");
        when(userRepository.save(any())).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(UUID.randomUUID());
            return u;
        });

        var result = authService.register(new AuthRequest.Register("new@test.com", "Pass1!abc"));

        assertThat(result.email()).isEqualTo("new@test.com");
        assertThat(result.roles()).isEqualTo("CUSTOMER");
    }

    @Test
    @DisplayName("register: duplicate email throws EmailAlreadyExistsException")
    void register_duplicateEmail_throws() {
        when(userRepository.existsByEmail("exists@test.com")).thenReturn(true);

        assertThatThrownBy(() ->
                authService.register(new AuthRequest.Register("exists@test.com", "Pass1!abc")))
                .isInstanceOf(EmailAlreadyExistsException.class);
    }

    @Test
    @DisplayName("login: valid credentials return tokens")
    void login_success() {
        UUID userId = UUID.randomUUID();
        User user   = User.builder().id(userId).email("u@test.com").passwordHash("hashed").roles("CUSTOMER").build();

        when(userRepository.findByEmail("u@test.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Pass1!abc", "hashed")).thenReturn(true);
        when(userRepository.save(any())).thenReturn(user);
        when(jwtService.generateAccessToken(any(), any(), any())).thenReturn("access-token");
        when(jwtService.generateRefreshToken(any(), any(), any())).thenReturn("refresh-token");

        var result = authService.login(new AuthRequest.Login("u@test.com", "Pass1!abc"));

        assertThat(result.accessToken()).isEqualTo("access-token");
        assertThat(result.tokenType()).isEqualTo("Bearer");
    }

    @Test
    @DisplayName("login: wrong password throws InvalidCredentialsException")
    void login_wrongPassword_throws() {
        User user = User.builder().id(UUID.randomUUID()).email("u@test.com").passwordHash("hashed").roles("CUSTOMER").build();
        when(userRepository.findByEmail("u@test.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "hashed")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new AuthRequest.Login("u@test.com", "wrong")))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    @DisplayName("login: unknown email throws InvalidCredentialsException")
    void login_unknownEmail_throws() {
        when(userRepository.findByEmail("nobody@test.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new AuthRequest.Login("nobody@test.com", "Pass1!abc")))
                .isInstanceOf(InvalidCredentialsException.class);
    }
}
