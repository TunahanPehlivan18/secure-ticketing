package com.ticketing.repository;

import com.ticketing.entity.Reservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.UUID;

public interface ReservationRepository extends JpaRepository<Reservation, UUID> {

    @Query("""
        SELECT COALESCE(SUM(r.seats), 0)
        FROM Reservation r
        WHERE r.eventId = :eventId
          AND r.status IN ('PENDING', 'CONFIRMED')
    """)
    int sumReservedSeats(@Param("eventId") UUID eventId);
}
