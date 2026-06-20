# Movie Ticket Booking System

A backend for a movie ticket booking platform "at scale": multiple cities → theaters →
screens → shows, with **seat-level booking**, **time-bound seat holds**, **configurable
pricing tiers & discount codes**, **payments**, **policy-based refunds**, **role-based
access control**, and **async notifications** — with correct behaviour under concurrent
booking of the same seat (no double-allocation).

Built with **Spring Boot 3 / Java 21 / PostgreSQL**.

---

## Table of contents

- [Tech stack & rationale](#tech-stack--rationale)
- [How to run](#how-to-run)
- [Architecture](#architecture)
- [Domain model](#domain-model)
- [Key design decisions](#key-design-decisions)
  - [Concurrency: no double-allocation](#concurrency-no-double-allocation)
  - [Time-bound seat holds](#time-bound-seat-holds)
  - [Pricing tiers & discounts](#pricing-tiers--discounts)
  - [Refunds under configurable policies](#refunds-under-configurable-policies)
  - [Non-blocking notifications](#non-blocking-notifications)
  - [Security & RBAC](#security--rbac)
- [API reference](#api-reference)
- [End-to-end example](#end-to-end-example)
- [Testing](#testing)

---

## Tech stack & rationale

| Choice | Why |
| --- | --- |
| **Java 21 + Spring Boot 3.3** | Modern LTS Java (records, switch patterns); Spring Boot is the conventional, productive choice for this kind of REST + persistence service. |
| **PostgreSQL** | The brief is "at scale" with concurrent seat booking. Postgres gives real row-level locking (`SELECT … FOR UPDATE`), which is the backbone of the no-double-allocation guarantee. |
| **Spring Data JPA / Hibernate** | Mature persistence with first-class pessimistic & optimistic locking. |
| **Spring Security + JWT (HS256)** | Stateless RBAC without sessions; clean fit for "basic role-based access control" while staying clear of out-of-scope OAuth/SSO/MFA. |
| **Bean Validation (Jakarta)** | Declarative request validation with a uniform error contract. |
| **springdoc-openapi (Swagger UI)** | Self-documenting, browsable API at `/swagger-ui.html`. |
| **JUnit 5 + Testcontainers** | Integration tests run against a **real PostgreSQL** so the concurrency/locking behaviour is genuinely exercised, not mocked. |

---

## How to run

### Prerequisites
- JDK 21 or newer (the project targets Java 21 bytecode and also builds/runs on newer JDKs)
- Maven 3.9+
- Docker (for a local PostgreSQL and for the integration tests)

### 1. Start PostgreSQL
```bash
docker run -d --name mbs-pg \
  -e POSTGRES_DB=moviebooking \
  -e POSTGRES_USER=moviebooking \
  -e POSTGRES_PASSWORD=moviebooking \
  -p 5432:5432 postgres:16-alpine
```

### 2. Run the app
The repository ships **source only** (`target/` is gitignored), so the app is built from
source. Either option below compiles first — there is no prebuilt jar to download.

```bash
# Option A — run directly from source (simplest)
mvn spring-boot:run

# Option B — build a jar, then run it (requires JDK 21 on your PATH)
mvn -DskipTests package
java -jar target/movie-booking-system-0.1.0.jar
```

The app boots on **http://localhost:8080**. Connection settings are overridable via env vars
(`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `HOLD_TTL_MINUTES`, …) — see
[`application.yml`](src/main/resources/application.yml).

### 3. Seeded data (dev convenience)
On first start the app seeds (toggle with `SEED_ENABLED=false`):
- **Admin user** → `admin@dmg.com` / `admin123`
- Pricing tiers (REGULAR ×1.0, PREMIUM ×1.5, VIP ×2.0, WEEKEND ×1.2)
- A discount code `WELCOME10` (10% off)
- A `STANDARD` refund policy (≥48h → 100%, ≥24h → 50%, else 0%)
- A city/theater/screen (with a seat layout), a movie, and one weekend show

### 4. Explore
Two ways to drive the API:
- **Web UI** — open **http://localhost:8080**. A lightweight single-page UI (vanilla
  HTML/JS, served as a static resource) covers the whole flow: login/register, browse a
  city's shows, pick seats on a seat map, hold (with a live countdown), confirm with a
  discount + payment method, view/cancel bookings, see notifications, and an admin panel for
  managing catalog/pricing/refund policies. Log in with the seeded admin to see admin tools.
- **Swagger UI** — open **http://localhost:8080/swagger-ui.html**, click **Authorize**,
  paste a JWT from `/auth/login`, and try endpoints directly.

> Note: a UI is *out of scope* per the brief — it's included only as a convenience for
> exploring the API. The REST API is the actual deliverable.

---

## Architecture

Feature-oriented packages under `com.dmg.moviebooking`:

```
auth          – register/login, JWT issuance
security      – JWT filter, principal, user-details, security config
user          – User + Role
catalog       – City, Theater, Screen, Seat, Movie (+ admin & browse APIs)
pricing       – PricingTier, DiscountCode, price computation & redemption
show          – Show + ShowSeat (the bookable unit), scheduling & browsing
booking       – SeatHold, Booking, BookingSeat, the booking engine + schedulers
payment       – Payment + mock PaymentGateway
refund        – RefundPolicy, Refund, policy-based refund computation
notification  – async notification delivery (events + listeners)
common        – BaseEntity, error model, global exception handling
config        – security, async, OpenAPI, data seeding
```

Layering per feature: **Controller → Service → Repository**, DTOs at the boundary
(entities are never serialized directly; `open-in-view` is disabled and read methods map to
DTOs inside their transaction).

---

## Domain model

```
City 1───* Theater 1───* Screen 1───* Seat
                                  │
Movie ────────────────* Show *────┘   (Show = Movie in a Screen at a time, with a base price)
                          │
                          1
                          │
                          *
                       ShowSeat   (one per physical Seat per Show; status + locked-in price)
                          ▲
            ┌─────────────┼───────────────┐
        SeatHold       Booking 1──* BookingSeat
                          │
                          ├── 1 Payment
                          └── 1 Refund (on cancellation)
```

`ShowSeat` is the heart of the model: it is the *bookable unit* and the row that concurrent
bookings contend over. Its status is `AVAILABLE → HELD → BOOKED` (and back to `AVAILABLE`
on hold-expiry, payment failure, or cancellation).

---

## Key design decisions

### Concurrency: no double-allocation

Every seat state transition is performed only after acquiring a **pessimistic write lock**
on the relevant `ShowSeat` rows:

```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("select ss from ShowSeat ss where ss.show.id = :showId and ss.id in :seatIds order by ss.id")
List<ShowSeat> lockSeats(Long showId, List<Long> seatIds);
```

- Two requests for the same seat **serialize** on that row lock. The first transitions
  `AVAILABLE → HELD`; the loser then reads the seat as `HELD`/`BOOKED` and is rejected with
  `409 SeatUnavailable`.
- Seats are always locked in a **deterministic id order**, so overlapping multi-seat
  requests can't deadlock.
- `ShowSeat` also carries an `@Version` column as an optimistic safety net.

This is proven by [`BookingConcurrencyIT`](src/test/java/com/dmg/moviebooking/booking/BookingConcurrencyIT.java):
16 threads race for a single seat → **exactly one** booking confirms; the seat ends `BOOKED`.

### Time-bound seat holds

Selecting seats creates a `SeatHold` (status `ACTIVE`, with `expiresAt = now + TTL`,
default 10 min) and flips the seats to `HELD`. A hold is then **confirmed** into a booking
or **released**:

- A scheduled sweeper ([`HoldExpiryScheduler`](src/main/java/com/dmg/moviebooking/booking/HoldExpiryScheduler.java))
  periodically releases expired holds (`HELD → AVAILABLE`, hold → `EXPIRED`).
- `createHold` also **lazily reclaims** expired holds first, so an abandoned hold never
  blocks a seat longer than necessary, even between sweeps.

### Pricing tiers & discounts

Final seat price is composed of **admin-configured, data-driven multipliers**, computed at
show-creation time and locked onto each `ShowSeat`:

```
price = basePrice × seatCategoryMultiplier × (weekend ? weekendMultiplier : 1)
```

- `PricingTier` rows of type `SEAT_CATEGORY` (REGULAR/PREMIUM/VIP) and `TEMPORAL` (WEEKEND)
  hold the multipliers; missing tiers default to ×1.0 so the system degrades gracefully.
- `DiscountCode` supports `PERCENTAGE` or `FLAT`, an optional validity window and a
  redemption cap. Redemption happens **under a pessimistic lock** inside the confirmed
  transaction (with an `@Version` guard) so a capped code can't be over-redeemed.

### Refunds under configurable policies

A `RefundPolicy` is a set of time-banded rules (`minHoursBeforeShow → refundPercentage`),
attached per show. On cancellation the refund % is the highest band the cancellation still
satisfies (e.g. 30h before a show with bands 48/24/0 → the 24h band → 50%). The computed
`Refund` is always recorded (even a 0% refund) for auditability.

### Non-blocking notifications

Confirmation and cancellation notifications are published as domain events and handled by
`@Async @TransactionalEventListener(AFTER_COMMIT)` listeners on a dedicated executor, so:
- the booking response is **never delayed** by notification work, and
- notifications are only sent for transactions that actually **committed**.

Reminders are emitted by a scheduler for confirmed bookings entering a lead window, made
idempotent by a `reminderSent` flag. Delivery is simulated (no real email/SMS provider in
scope) and persisted as `Notification` rows, viewable at `GET /api/notifications`.

### Security & RBAC

Stateless JWT. URL rules: `/auth/**` and API docs are public; `/api/admin/**` requires
`ROLE_ADMIN`; everything else under `/api/**` requires authentication. Public
self-registration always creates a `CUSTOMER`; admins are seeded.

> Implementation note: `/error` is permitted so the servlet **ERROR dispatch** (which
> re-enters the filter chain anonymously) doesn't mask a legitimate `403` as a `401`.
> Guarded by a regression test.

---

## API reference

All `/api/**` endpoints require `Authorization: Bearer <token>`.

### Auth
| Method | Path | Role | Description |
| --- | --- | --- | --- |
| POST | `/auth/register` | public | Register a customer, returns a JWT |
| POST | `/auth/login` | public | Authenticate, returns a JWT |

### Admin — catalog / pricing / refund policies (ROLE_ADMIN)
| Method | Path | Description |
| --- | --- | --- |
| POST | `/api/admin/catalog/cities` | Create a city |
| POST | `/api/admin/catalog/theaters` | Create a theater |
| POST | `/api/admin/catalog/screens` | Create a screen + seat layout |
| POST | `/api/admin/catalog/movies` | Create a movie |
| POST | `/api/admin/shows` | Schedule a show (materialises priced seats) |
| PUT  | `/api/admin/pricing/tiers` | Upsert a pricing tier |
| GET  | `/api/admin/pricing/tiers` | List pricing tiers |
| POST | `/api/admin/pricing/discounts` | Create a discount code |
| GET  | `/api/admin/pricing/discounts` | List discount codes |
| POST | `/api/admin/refund-policies` | Create a refund policy |
| GET  | `/api/admin/refund-policies` | List refund policies |

### Browse (any authenticated user)
| Method | Path | Description |
| --- | --- | --- |
| GET | `/api/catalog/cities` | List cities |
| GET | `/api/catalog/cities/{id}/theaters` | Theaters in a city |
| GET | `/api/catalog/theaters/{id}/screens` | Screens in a theater |
| GET | `/api/catalog/movies` | List movies |
| GET | `/api/shows?cityId=&movieId=` | Upcoming shows by city or movie |
| GET | `/api/shows/{id}/seats` | Seat map: per-seat price + availability |

### Booking (customer)
| Method | Path | Description |
| --- | --- | --- |
| POST | `/api/bookings/holds` | Hold selected seats (time-bound) |
| POST | `/api/bookings/confirm` | Charge payment & confirm a hold |
| POST | `/api/bookings/{id}/cancel` | Cancel & refund per policy |
| GET  | `/api/bookings` | Booking history |
| GET  | `/api/bookings/{id}` | Booking detail |
| GET  | `/api/notifications` | The user's notifications |

**Status codes**: `400` validation/semantic error · `401` unauthenticated · `403`
forbidden · `404` not found · `409` conflict / seat unavailable / illegal transition ·
`402` payment declined.

---

## End-to-end example

```bash
B=http://localhost:8080

# Customer
TOKEN=$(curl -s -X POST $B/auth/register -H 'Content-Type: application/json' \
  -d '{"email":"alice@example.com","password":"password123","fullName":"Alice"}' \
  | python3 -c 'import sys,json;print(json.load(sys.stdin)["token"])')
AUTH="Authorization: Bearer $TOKEN"

# Browse the seeded show + its seat map
curl -s "$B/api/shows?cityId=1" -H "$AUTH"
curl -s "$B/api/shows/1/seats" -H "$AUTH"

# Hold two seats, then confirm with a discount
curl -s -X POST $B/api/bookings/holds -H "$AUTH" -H 'Content-Type: application/json' \
  -d '{"showId":1,"showSeatIds":[1,2]}'
curl -s -X POST $B/api/bookings/confirm -H "$AUTH" -H 'Content-Type: application/json' \
  -d '{"holdId":1,"discountCode":"WELCOME10","paymentMethod":"CARD"}'

# History, then cancel (refunded per policy)
curl -s $B/api/bookings -H "$AUTH"
curl -s -X POST $B/api/bookings/1/cancel -H "$AUTH"
```

> Tip: pass `"paymentMethod":"FAIL_TEST"` to exercise the payment-decline path
> (booking → `FAILED`, seats released, `402` returned).

---

## Testing

```bash
mvn test      # unit tests only
mvn verify    # unit + integration tests (Testcontainers; needs Docker)
```

- **Unit** — pure logic with no Spring: refund-band selection
  ([`RefundPolicyTest`](src/test/java/com/dmg/moviebooking/refund/RefundPolicyTest.java)),
  price composition ([`PricingServiceTest`](src/test/java/com/dmg/moviebooking/pricing/PricingServiceTest.java)).
- **Integration (Testcontainers + real PostgreSQL)**:
  - [`BookingFlowIT`](src/test/java/com/dmg/moviebooking/booking/BookingFlowIT.java) —
    hold→confirm, discount math, payment-failure rollback, cancellation+refund, double-hold rejection.
  - [`BookingConcurrencyIT`](src/test/java/com/dmg/moviebooking/booking/BookingConcurrencyIT.java) —
    16-way race on one seat → exactly one winner.
  - [`HoldExpiryIT`](src/test/java/com/dmg/moviebooking/booking/HoldExpiryIT.java) —
    expiry releases seats; expired seats are re-bookable.
  - [`AuthAndRbacIT`](src/test/java/com/dmg/moviebooking/auth/AuthAndRbacIT.java) —
    auth required, customer browse allowed, admin endpoints forbidden for customers.

Integration tests use the `*IT` suffix and run in the `verify` phase via the Failsafe plugin.

> Docker note: with very recent Docker Engine releases, Testcontainers needs a current
> client. This project uses Testcontainers 1.21.x; if you hit a Docker API-version error,
> ensure Docker Desktop is up to date.

