package com.ticketing.repository;

import com.ticketing.entity.IdempotencyKey;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface IdempotencyKeyRepository extends JpaRepository<IdempotencyKey, UUID> {

    Optional<IdempotencyKey> findByKeyAndEndpointAndUserId(String key, String endpoint, UUID userId);

    @Modifying
    @Query("DELETE FROM IdempotencyKey ik WHERE ik.createdAt < :expiry")
    void deleteExpiredKeys(@Param("expiry") Instant expiry);
}
