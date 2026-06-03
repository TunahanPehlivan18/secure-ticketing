# Secure Ticketing & Reservation API

Spring Boot 3.3 · Java 21 · JWT · Bucket4j · OpenAPI

---

## Quick Start

### Prerequisites
- Java 21+
- Maven 3.9+

### Run (dev profile)

```bash
JWT_SECRET=404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970 \
  mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

- Swagger UI → http://localhost:8080/swagger-ui.html
- H2 Console → http://localhost:8080/h2-console (`jdbc:h2:mem:ticketingdb`)
- Actuator   → http://localhost:8080/actuator/health

### Docker (optional)

```yaml
services:
  api:
    build: .
    ports:
      - "8080:8080"
    environment:
      SPRING_PROFILES_ACTIVE: dev
      JWT_SECRET: "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970"
```

---

## Profiles

| Profile    | DB            | DDL         | Swagger | DataLoader | Log   |
|------------|---------------|-------------|---------|------------|-------|
| `dev`      | H2 in-memory  | create-drop | ✅      | ✅          | DEBUG |
| `test`     | Real DB (env) | validate    | ❌      | ❌          | INFO  |
| `prod`     | Real DB (env) | validate    | ❌      | ❌          | INFO  |
| `disaster` | Prod DB (env) | validate    | ❌      | ❌          | DEBUG |

> ⚠️ `create-drop` only on `dev`. All other profiles use `validate`.

---

## Seed Users (dev only)

| Email | Password | Roles |
|---|---|---|
| `admin@ticketing.com` | `Admin123!` | ADMIN, ORGANIZER, CUSTOMER |
| `organizer@ticketing.com` | `Organizer123!` | ORGANIZER |
| `customer@ticketing.com` | `Customer123!` | CUSTOMER |

---

## Environment Variables

| Variable | Required | Description |
|---|---|---|
| `JWT_SECRET` | Always | Base64 HMAC-SHA256 signing key |
| `PROD_DB_URL` | prod/disaster | JDBC URL |
| `PROD_DB_USERNAME` | prod/disaster | DB username |
| `PROD_DB_PASSWORD` | prod/disaster | DB password |
| `TEST_DB_URL` | test | JDBC URL |
| `TEST_DB_USERNAME` | test | DB username |
| `TEST_DB_PASSWORD` | test | DB password |

---

## Auth Flow

### Login

```http
POST /api/auth/login
Content-Type: application/json

{ "email": "organizer@ticketing.com", "password": "Organizer123!" }
```

**Response:**
```json
{
  "accessToken":  "eyJhbGciOiJIUzI1NiJ9...",
  "refreshToken": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType":    "Bearer",
  "expiresIn":    900
}
```

### Use Token

```http
Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
```

### Sample JWT Payload

```json
{
  "sub":   "550e8400-e29b-41d4-a716-446655440002",
  "email": "organizer@ticketing.com",
  "roles": "ORGANIZER",
  "type":  "access",
  "iat":   1717000000,
  "exp":   1717000900
}
```

**Strategy:** Access token 15 min (stateless). Refresh token 7 days (renews access token only).

---

## API Reference

### Authentication

| Method | Path | Auth | Description |
|---|---|---|---|
| POST | `/api/auth/register` | Public | Register (CUSTOMER role) |
| POST | `/api/auth/login` | Public | Login, receive tokens |
| POST | `/api/auth/refresh` | Public | Refresh access token |

### Events

| Method | Path | Roles | Description |
|---|---|---|---|
| POST | `/api/events` | ORGANIZER, ADMIN | Create draft event |
| PUT | `/api/events/{id}` | Owner, ADMIN | Update event |
| POST | `/api/events/{id}/publish` | Owner, ADMIN | Publish draft |
| GET | `/api/events?ownerId=` | ORGANIZER, ADMIN | List events |
| GET | `/api/events/public` | Public | Discover published events |

### Reservations

| Method | Path | Roles | Description |
|---|---|---|---|
| POST | `/api/events/{id}/reservations` | CUSTOMER | Create reservation* |
| POST | `/api/reservations/{id}/confirm` | CUSTOMER, ADMIN | Confirm |
| POST | `/api/reservations/{id}/cancel` | CUSTOMER, ADMIN | Cancel |

*Requires `Idempotency-Key: <uuid>` header.

---

## Idempotency

| Scenario | Result |
|---|---|
| First call | Execute and cache response |
| Duplicate (same key + same body) | Return cached response |
| Same key + different body | `400 Bad Request` |
| After 24h TTL | Key expired, treated as new |

Unique constraint: `(key, endpoint, user_id)` — isolates key space per user.

---

## Architectural Decisions (ADR)

### ADR-001: Oversell Prevention — Optimistic Locking
`@Version` on `Event`. Concurrent transactions reading the same version → one gets
`OptimisticLockingFailureException` → 409. Better throughput than pessimistic locking, no deadlock risk.

### ADR-002: Idempotency — DB Table
`idempotency_key` table with `(key, endpoint, user_id)` unique constraint.
PROCESSING → COMPLETED. Survives restarts. Keys TTL-cleaned hourly.

### ADR-003: Audit Logging — AOP
`@Auditable` + `@AfterReturning` aspect. Zero business logic pollution.
Failures are swallowed — never break main flow.

### ADR-004: Roles — Comma-Separated String
`"ADMIN,ORGANIZER"` in a single `VARCHAR`. Avoids a join table for a small, bounded role set.

### ADR-005: Rate Limiting — Bucket4j In-Memory
Token bucket per IP. Capacities read from `application.yml` via `@Value` —
each profile overrides. Production: replace with Redis-backed Bucket4j.

### ADR-006: Profile Isolation
`create-drop` and seed data confined to `dev` only.
Prevents accidental data loss on shared environments.

---

## Testing

```bash
# All tests
mvn test

# Specific suite
mvn test -Dtest=OversellConcurrencyTest
```

| Suite | Class | Coverage |
|---|---|---|
| Unit | `AuthServiceTest` | Register, login, credentials |
| Unit | `ReservationServiceTest` | State transitions, access control |
| Integration | `AuthAndEventIntegrationTest` | Full HTTP stack |
| Security | `RoleBasedSecurityTest` | Role enforcement, tampered tokens |
| Concurrency | `OversellConcurrencyTest` | 20 threads, capacity=10, no oversell |

---

## Tech Stack

| Concern | Technology |
|---|---|
| Framework | Spring Boot 3.3 |
| Language | Java 21 |
| Security | Spring Security 6 + JJWT 0.12.5 |
| Database | H2 (dev), any JDBC (prod) |
| ORM | Spring Data JPA / Hibernate 6 |
| Rate Limiting | Bucket4j 8.10.1 (core, @Value wired) |
| API Docs | SpringDoc OpenAPI 2.5.0 |
| Observability | Spring Actuator |
| Build | Maven 3.9 |
