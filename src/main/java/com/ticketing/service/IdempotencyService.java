package com.ticketing.service;

import com.ticketing.entity.IdempotencyKey;
import com.ticketing.entity.IdempotencyStatus;
import com.ticketing.repository.IdempotencyKeyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class IdempotencyService {

    private final IdempotencyKeyRepository idempotencyKeyRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Optional<IdempotencyKey> findExisting(String key, String endpoint, UUID userId) {
        return idempotencyKeyRepository.findByKeyAndEndpointAndUserId(key, endpoint, userId);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public IdempotencyKey createProcessing(String key, String endpoint, UUID userId, String requestBody) {
        return idempotencyKeyRepository.save(IdempotencyKey.builder()
                .key(key)
                .endpoint(endpoint)
                .userId(userId)
                .requestHash(hash(requestBody))
                .status(IdempotencyStatus.PROCESSING)
                .responseStatus(0)
                .build());
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markCompleted(IdempotencyKey ik, String responseBody, int responseStatus) {
        ik.setResponseBody(responseBody);
        ik.setResponseStatus(responseStatus);
        ik.setStatus(IdempotencyStatus.COMPLETED);
        idempotencyKeyRepository.save(ik);
        log.debug("Idempotency key completed: key={} endpoint={} userId={} status={}",
                ik.getKey(), ik.getEndpoint(), ik.getUserId(), responseStatus);
    }

    public void validateRequestHash(IdempotencyKey existing, String requestBody) {
        if (!existing.getRequestHash().equals(hash(requestBody))) {
            log.warn("Idempotency key reused with different body: key={} endpoint={} userId={}",
                    existing.getKey(), existing.getEndpoint(), existing.getUserId());
            throw new IllegalArgumentException("Idempotency key reused with different request body.");
        }
    }

    public static String hash(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes).substring(0, 16);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }

    @Scheduled(fixedRate = 3_600_000)
    @Transactional
    public void cleanupExpiredKeys() {
        Instant cutoff = Instant.now().minusSeconds(86400);
        idempotencyKeyRepository.deleteExpiredKeys(cutoff);
        log.debug("Cleaned up idempotency keys older than: cutoff={}", cutoff);
    }
}
