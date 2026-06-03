package com.ticketing.config;

import com.ticketing.entity.User;
import com.ticketing.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@Profile("dev")
@RequiredArgsConstructor
public class DataLoader implements ApplicationRunner {

    private final UserRepository  userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(ApplicationArguments args) {
        if (userRepository.count() > 0) return;

        List<User> seedUsers = List.of(
            User.builder()
                .id(UUID.fromString("550e8400-e29b-41d4-a716-446655440001"))
                .email("admin@ticketing.com")
                .passwordHash(passwordEncoder.encode("Admin123!"))
                .roles("ADMIN,ORGANIZER,CUSTOMER")
                .build(),
            User.builder()
                .id(UUID.fromString("550e8400-e29b-41d4-a716-446655440002"))
                .email("organizer@ticketing.com")
                .passwordHash(passwordEncoder.encode("Organizer123!"))
                .roles("ORGANIZER")
                .build(),
            User.builder()
                .id(UUID.fromString("550e8400-e29b-41d4-a716-446655440003"))
                .email("customer@ticketing.com")
                .passwordHash(passwordEncoder.encode("Customer123!"))
                .roles("CUSTOMER")
                .build()
        );

        userRepository.saveAll(seedUsers);
        log.info("Seeded {} dev users", seedUsers.size());
    }
}
