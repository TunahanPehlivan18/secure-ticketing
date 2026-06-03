package com.ticketing.concurrency;

import com.ticketing.dto.request.Requests.ReservationRequest;
import com.ticketing.entity.*;
import com.ticketing.repository.*;
import com.ticketing.service.ReservationService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class OversellConcurrencyTest {

    @Autowired ReservationService    reservationService;
    @Autowired EventRepository       eventRepository;
    @Autowired UserRepository        userRepository;
    @Autowired ReservationRepository reservationRepository;

    private UUID       eventId;
    private List<UUID> userIds;

    @BeforeEach
    void setup() {
        Event event = eventRepository.save(Event.builder()
                .ownerId(UUID.fromString("550e8400-e29b-41d4-a716-446655440002"))
                .title("Concurrency Test Event")
                .venue("Test Hall")
                .startsAt(Instant.now().plus(1, ChronoUnit.DAYS))
                .endsAt(Instant.now().plus(2, ChronoUnit.DAYS))
                .capacity(10)
                .published(true)
                .build());
        eventId = event.getId();

        userIds = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            User u = userRepository.save(User.builder()
                    .email("concurrent" + i + "@test.com")
                    .passwordHash("hash")
                    .roles("CUSTOMER")
                    .build());
            userIds.add(u.getId());
        }
    }

    @Test
    @DisplayName("20 concurrent threads on capacity-10 event: reserved seats must not exceed 10")
    void concurrentReservations_noOversell() throws InterruptedException {
        int             threadCount  = 20;
        CountDownLatch  startLatch   = new CountDownLatch(1);
        CountDownLatch  doneLatch    = new CountDownLatch(threadCount);
        AtomicInteger   successCount = new AtomicInteger(0);
        AtomicInteger   failCount    = new AtomicInteger(0);
        ExecutorService executor     = Executors.newFixedThreadPool(threadCount);

        for (int i = 0; i < threadCount; i++) {
            final UUID   userId  = userIds.get(i);
            final String idemKey = UUID.randomUUID().toString();
            executor.submit(() -> {
                try {
                    startLatch.await();
                    reservationService.createReservation(eventId, new ReservationRequest(1), userId, idemKey);
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    failCount.incrementAndGet();
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        startLatch.countDown();
        doneLatch.await(30, TimeUnit.SECONDS);
        executor.shutdown();

        int totalSeats = reservationRepository.sumReservedSeats(eventId);
        System.out.printf("Successes=%d Failures=%d TotalSeatsInDB=%d%n",
                successCount.get(), failCount.get(), totalSeats);

        assertThat(totalSeats)
                .as("Reserved seats must never exceed capacity")
                .isLessThanOrEqualTo(10);

        assertThat(successCount.get() + failCount.get())
                .as("All threads must complete")
                .isEqualTo(threadCount);
    }
}
