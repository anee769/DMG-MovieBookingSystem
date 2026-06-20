# CLAUDE.md

Guidance for AI agents (and humans) working in this repository, plus a record of how the
project was built with Claude Code.

---

## Project in one line

A Spring Boot 3 / Java 21 / PostgreSQL backend for a movie ticket booking system with
seat-level booking, time-bound holds, configurable pricing & refunds, payments, RBAC, and
async notifications — concurrency-safe against double-allocation. See [README.md](README.md).

## Build / run / test

```bash
# Postgres for local run
docker run -d --name mbs-pg -e POSTGRES_DB=moviebooking -e POSTGRES_USER=moviebooking \
  -e POSTGRES_PASSWORD=moviebooking -p 5432:5432 postgres:16-alpine

mvn spring-boot:run        # run (seeds admin@dmg.com / admin123 on first start)
mvn test                   # unit tests
mvn verify                 # unit + Testcontainers integration tests (needs Docker)
```

## Conventions to follow

- **Layering:** Controller → Service → Repository. Controllers stay thin; business rules and
  `@Transactional` boundaries live in services.
- **DTOs at the boundary:** never serialize JPA entities. `open-in-view` is disabled; read
  methods map entities → DTOs *inside* the transaction. Request/response DTOs are Java
  `record`s grouped per feature (e.g. `CatalogDtos`, `BookingDtos`).
- **Repositories** are grouped as nested interfaces (e.g. `CatalogRepositories.CityRepository`);
  this requires `@EnableJpaRepositories(considerNestedRepositories = true)` on the app class.
- **Entities** extend `BaseEntity` (id + audit timestamps) and use Lombok `@Getter/@Setter`.
- **Errors:** throw the exceptions in `common.exception.ApiExceptions`; `GlobalExceptionHandler`
  maps them to the uniform `ApiError` body and the right HTTP status. Don't write ad-hoc error
  JSON in controllers.
- **Money:** always `BigDecimal`, scale 2, `RoundingMode.HALF_UP`.
- **Concurrency:** any change to `ShowSeat` status must go through
  `ShowSeatRepository.lockSeats(...)` (pessimistic write lock, ordered by id). Do not mutate
  seat status without holding that lock.
- **Validation:** annotate request DTOs with Jakarta Bean Validation and use `@Valid` in
  controllers.
- **Tests:** integration tests end in `*IT` (Failsafe, `verify` phase) and extend
  `AbstractIntegrationTest` (real Postgres via Testcontainers). Build fixtures through
  `TestDataFactory` so tests exercise real code paths. Pure-logic tests end in `*Test`
  (Surefire, `test` phase).
- **Commits:** plain messages, no `Co-Authored-By` trailer.

## Gotchas discovered while building

- **`/error` must be permitted in Spring Security.** When an authorized-role check fails,
  `sendError(403)` triggers a servlet ERROR dispatch that re-enters the filter chain
  anonymously; if `/error` isn't permitted, the entry point overwrites the `403` with a
  `401`. There is a regression test for this in `AuthAndRbacIT`.
- **Testcontainers + recent Docker Engine:** older Testcontainers/docker-java negotiate an
  API version the daemon rejects. Pinned Testcontainers to 1.21.x.
- **Lombok + JDK:** the JDK in use required a current Lombok (pinned `lombok.version`),
  configured as an explicit annotation processor path in the compiler plugin.

---

## AI workflow used (how this was built)

The project was developed end-to-end with **Claude Code** (Opus), driving the work directly
in the repo:

1. **Scoping from the brief.** Read the assignment PDF, separated in-scope vs out-of-scope,
   and confirmed the core stack choices (PostgreSQL, JWT, Maven, Java 21) before writing code.
2. **Outside-in build.** Scaffolded the Maven project and config, then the domain model, then
   repositories → services → controllers, feature by feature (catalog, pricing, shows,
   booking, payment, refund, notification), committing in logical milestones.
3. **Compile-and-fix loops.** Ran `mvn compile`/`mvn verify` repeatedly; fixed issues as they
   surfaced (Lombok/JDK, nested-repository scanning, Testcontainers/Docker API version,
   generics).
4. **Test-driven confidence for the hard parts.** Wrote unit tests for pure logic and
   Testcontainers integration tests for the booking flow, **concurrency** (16-way seat race),
   hold expiry, and RBAC.
5. **Runtime verification.** Booted the app against a real Postgres and exercised the full
   flow over HTTP (register → browse → hold → confirm-with-discount → history → cancel/refund
   → notifications). This surfaced the `401-vs-403` ERROR-dispatch bug, which was fixed and
   covered by a regression test.

### Skills used during development

- **`pdf`** — to read and extract the assignment brief from the provided PDF.
- General Claude Code tooling: file editing, `Bash` for Maven/Docker/curl, and the
  built-in test/verify loop. No other domain skills were required for this build.
