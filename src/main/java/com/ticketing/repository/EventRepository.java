package com.ticketing.repository;

import com.ticketing.entity.Event;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface EventRepository extends JpaRepository<Event, UUID> {

    List<Event> findByOwnerId(UUID ownerId);

    @Query("""
        SELECT e FROM Event e
        WHERE e.published = true
          AND (:from IS NULL OR e.startsAt >= :from)
          AND (:to   IS NULL OR e.endsAt   <= :to)
          AND (:q    IS NULL OR LOWER(e.title) LIKE LOWER(CONCAT('%', :q, '%'))
                             OR LOWER(e.venue) LIKE LOWER(CONCAT('%', :q, '%')))
        ORDER BY e.startsAt ASC
    """)
    Page<Event> findPublicEvents(
            @Param("from") Instant from,
            @Param("to")   Instant to,
            @Param("q")    String q,
            Pageable pageable
    );
}
