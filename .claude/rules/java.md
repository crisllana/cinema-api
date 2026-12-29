---
paths:
  - "**/*.java"
---

# Java decisions for this project

Only what is specific to cinema-api; standard Java and Spring practice is assumed.

## Time and settings

- "Now" always comes from the injected `java.time.Clock` (`LocalDateTime.now(clock)`), never
  `Instant.now()` / `LocalDateTime.now()` without it. Times are in the cinema time zone
  (`cinema.time-zone`), so there are no offsets or `ZonedDateTime` in entities or DTOs.
- New settings go under `cinema.` as fields of the `CinemaProperties` record, with a
  `@DefaultValue`.

## Layers and errors

- Package by feature: `com.cinema.api.<feature>` (`movie`, `room`, `screening`, `billboard`,
  `purchase`), plus the shared `config` and `error` packages.
- Entities are never returned from controllers; map them to response records.
- `spring.jpa.open-in-view` is off: load everything a response needs inside the service
  transaction, or you get `LazyInitializationException` at serialization time.
- Domain errors are one concrete class per case (`MovieNotFoundException`) extending
  `NotFoundException`, `ConflictException` or `BusinessRuleException`; `GlobalExceptionHandler`
  maps them, so controllers have no `@ExceptionHandler` methods. Which status for which case:
  the Errors section of `README.md`.
- `ApiError` is a public contract (README, web UI): don't rename or remove its fields. A 500
  never exposes internals.
- When an endpoint changes, update its section in `README.md` and add an
  `@Operation(summary = "...")` for Swagger UI.
- Entities that can be edited concurrently have a `@Version` column (optimistic locking);
  `GlobalExceptionHandler` turns the resulting `OptimisticLockingFailureException` into a 409.
  Write changes with `saveAndFlush` so a stale version fails inside the service call.
- Never log a customer email.

## Seat sales

- Lock the screening with a pessimistic lock (`SELECT … FOR UPDATE`) inside the purchase
  transaction. The unique constraint on `tickets (screening_id, seat_row, seat_number)` is the
  last safety net: translate its violation into a `ConflictException`.
- Run the purchase with `@Transactional(isolation = Isolation.READ_COMMITTED)`: under MySQL's
  default REPEATABLE READ, the sold-seats check after waiting for the screening lock reads the
  snapshot taken before the wait and misses tickets another buyer just committed. Prove it with
  an `[it]` test that starts two purchases at once.
- Scheduling screenings has no lock: there is a single manager, so concurrent scheduling of the
  same room is not expected.

## Checks

- Spotless owns formatting: run `./mvnw spotless:apply`, never format by hand.
- SpotBugs runs on `verify`. Fix findings; add an exclusion to `spotbugs-exclude.xml` only with a
  comment explaining why it is a false positive.
