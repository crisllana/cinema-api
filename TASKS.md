# cinema-api: plan and task list

Ticketing for a cinema. A web UI shows the movies with the days and times they are screened; a
small calendar lets the user change the day and see that day's movies, and the user can buy
tickets choosing their seats. Backed by a REST API and a MySQL database. Built on the same base as
`booking-api`.

**Stack:** Java 21, Maven (wrapper), Spring Boot 4.1, MySQL 8, Flyway, springdoc (Swagger UI),
Testcontainers; browser (E2E) tests chosen with the first UI page (task 6). **UI:** static HTML/CSS/JavaScript served by Spring Boot
from `src/main/resources/static`, calling the REST API with `fetch` (no separate frontend build).

## Actors

- **Customer:** anonymous visitor of the web UI who browses the billboard and buys tickets.
- **Manager:** cinema staff who maintains movies, rooms and screenings. Until security is added
  (see Next steps) the manager uses the REST API directly (Swagger UI); there is no admin page.

## How tasks are written

Every functional task is a **use case** of one actor and is delivered as a vertical slice
(migration + entity + repository + service + controller + UI when applicable). Each use case has:
- A user story: *As a … I want … so that …*.
- **Acceptance criteria (AC):** each one is observable by the actor and is covered by at least one
  automated test; the test layer is given in brackets.
- **Implementation:** the technical pieces needed.

Only the project setup and the demo data are purely technical tasks.

## Conventions

Project rules (commands, Git, testing) are in `CLAUDE.md`, code rules in `.claude/rules/`, and the
API conventions and error codes in `README.md`. Two that shape this plan:
- **Time:** "now" comes from an injected `Clock`, in the cinema time zone (`cinema.time-zone`,
  default `Europe/Madrid`), so every time rule below is testable.
- **Test layers:** each acceptance criterion names its layer in brackets: `[unit]`, `[web]`,
  `[jpa]`, `[it]` or `[e2e]` (setup in `.claude/rules/tests.md`). Visual styling is checked
  manually, not tested.

## Domain model (schema versioned with Flyway)

- `movies`: id, title (unique), synopsis, genre, duration_minutes, age_rating, poster_url, active.
- `rooms`: id, name (unique), seat_rows, seats_per_row.
- `screenings`: id, movie_id, room_id, start_time, end_time, price (`DECIMAL`).
  Index on `(room_id, start_time, end_time)`.
- `purchases`: id, screening_id, buyer_email, total_price (`DECIMAL`), created_at.
- `tickets`: id, purchase_id, screening_id, seat_row, seat_number, price.
  Unique on `(screening_id, seat_row, seat_number)`, so a seat can never be sold twice.

## Endpoints

The endpoint list, with request and response examples, is in `README.md`. Each use case below
names the endpoints it delivers.

## Tasks

### 1. Project setup (`feature/1-project-setup`) — technical
- [x] Maven skeleton with Spring Boot 4.1 / Java 21 and Maven wrapper, based on `booking-api` (add it
      with `git add -f .mvn/wrapper/maven-wrapper.properties`, because `~/.gitignore_global` ignores `.mvn`).
- [x] `compose.yaml` with local MySQL 8, `application.properties`, `.gitignore`, `CLAUDE.md`.
- [x] Testcontainers configuration and `contextLoads` test.
- [x] `ApiError` + `GlobalExceptionHandler` ported from `booking-api` (400/404/405/409/500), plus a
      `BusinessRuleException` mapped to 422. Tested [web] with a test-only controller that throws
      each exception and checks status and `ApiError` body.
- [x] springdoc (Swagger UI at `/swagger-ui.html`) and Actuator (`/actuator/health`). Tested [it]:
      `/v3/api-docs` and `/actuator/health` return 200.
- [x] `Clock` bean and `cinema.time-zone` property.
- [x] Initial `README.md` (documentation, no tests).

### 2. UC-01 Manager maintains the movie catalogue (`feature/2-manage-movies`)
*As a manager I want to add, edit and withdraw movies so that the billboard only offers what the
cinema is showing.*
- AC:
  - [ ] Creating a valid movie returns 201 with its data and it appears in `GET /movies`. [web, unit, jpa]
  - [ ] Missing or invalid fields (empty title, duration ≤ 0, …) return 400 with the field errors. [web]
  - [ ] A title that already exists returns 409. [unit, jpa]
  - [ ] Editing a movie changes its data; an unknown id returns 404. [web, unit]
  - [ ] Deleting a movie hides it from `GET /movies` and `GET /movies/{id}` (404) but keeps the row
        (`active = false`). [unit, jpa]
- Implementation:
  - [ ] Migration `V1__create_movies.sql`, `Movie` entity, `MovieRepository`.
  - [ ] `MovieService`, `MovieController`, DTOs with Bean Validation, `MovieNotFoundException` → 404.

### 3. UC-02 Manager sets up the rooms (`feature/3-manage-rooms`)
*As a manager I want to register the cinema rooms with their seat layout so that screenings can be
scheduled in them and customers can choose seats.*
- AC:
  - [ ] Creating a room with name, rows and seats per row returns 201; it appears in `GET /rooms`. [web, unit, jpa]
  - [ ] Rows or seats per row ≤ 0 (or above a configured maximum) return 400. [web]
  - [ ] A room name that already exists returns 409. [unit, jpa]
- Implementation:
  - [ ] Migration `V2__create_rooms.sql`, `Room` entity, repository, service, controller.

### 4. UC-03 Manager schedules a screening (`feature/4-schedule-screening`)
*As a manager I want to schedule a movie in a room at a given time and price so that customers can
buy tickets for it.*
- AC:
  - [ ] A valid screening returns 201 with `end_time = start_time + movie duration + cleaning time`
        (`cinema.cleaning-minutes`, default 15). [unit, web]
  - [ ] A screening that overlaps another in the same room (`start < otherEnd AND end > otherStart`)
        returns 409; back-to-back screenings (end = next start) are allowed. [unit, jpa]
  - [ ] A start time in the past (relative to the `Clock`) returns 422. [unit]
  - [ ] An inactive movie returns 422; an unknown movie or room returns 404. [unit]
  - [ ] Price ≤ 0 or missing returns 400. [web]
  - [ ] `GET /screenings/{id}` returns movie, room, times and price; unknown id returns 404. [web, unit]
- Implementation:
  - [ ] Migration `V3__create_screenings.sql`, `Screening` entity, repository with the overlap query.
  - [ ] `ScreeningService`, `ScreeningController`.

### 5. Demo data (`feature/5-demo-data`) — technical
*So that the customer use cases can be tried manually and in demos.*
- [ ] Sample movies, rooms and screenings for the next 14 days, loaded only with the `dev` profile.
- [ ] Tested [it]: without the `dev` profile the tables are empty; with `dev` there are active
      movies, rooms and future screenings for each of the next 7 days.

### 6. UC-05 Customer browses today's billboard (`feature/6-browse-billboard`)
*As a customer I want to see the movies showing on a day, with their times, so that I can decide
what to watch.*
- AC:
  - [ ] Opening `http://localhost:8080` shows today's movies as cards (poster, title, age rating,
        duration) with their screening times sorted ascending. [e2e]
  - [ ] `GET /billboard?date=` returns only active movies with screenings that day, each with its
        screenings sorted by time; movies sorted by title. [unit, jpa, web]
  - [ ] Without `date` it uses today in the cinema time zone. [unit]
  - [ ] For today, screenings that already started are not listed. [unit]
  - [ ] A day without screenings returns an empty list and the UI shows "No screenings for this
        day". [web, e2e]
  - [ ] An invalid `date` returns 400. [web]
- Implementation:
  - [ ] `BillboardService`, `BillboardController`.
  - [ ] Base layout and styles (header, responsive grid of movie cards) and billboard page.
  - [ ] E2E test setup: a base class running the app on a random port with Testcontainers and a
        browser. Playwright for Java does not support macOS 12 (its browsers and bundled
        Node.js refuse to run there), so either develop on a supported system or use Selenium
        with a browser in a Testcontainers Docker container.

### 7. UC-06 Customer picks another day in the calendar (`feature/7-billboard-calendar`)
*As a customer I want a small calendar to change the day so that I can plan which day to go.*
- AC:
  - [ ] The calendar shows the current month with today selected. [e2e]
  - [ ] Days with screenings are highlighted; past days are disabled and cannot be selected. [e2e]
  - [ ] Clicking a highlighted day reloads the billboard with that day's movies. [e2e]
  - [ ] Navigating to the next month loads its highlighted days. [e2e]
  - [ ] `GET /billboard/dates?from=&to=` returns the distinct days with screenings of active movies
        in the range, sorted. [unit, jpa, web]
  - [ ] Missing `from`/`to`, `from` after `to` or a range above 62 days returns 400. [web]
- Implementation:
  - [ ] Query of distinct screening days, endpoint, calendar component in the billboard page.

### 8. UC-07 Customer checks a movie's details (`feature/8-movie-detail`)
*As a customer I want to see a movie's synopsis and all its upcoming screenings so that I can pick
the most convenient one.*
- AC:
  - [ ] Clicking a movie card opens its detail page with poster, synopsis, genre, age rating and
        duration. [e2e]
  - [ ] The page lists its upcoming screenings grouped by day, with time and room. [e2e]
  - [ ] `GET /movies/{id}/screenings?from=&to=` returns only future screenings sorted by time
        (default range: next 14 days); unknown or inactive movie returns 404. [unit, jpa, web]
  - [ ] Opening the detail of a withdrawn movie shows a "Movie not available" message. [e2e]
- Implementation:
  - [ ] Endpoint in `MovieController` / `ScreeningService`, movie detail page.

### 9. UC-08 Customer chooses seats (`feature/9-choose-seats`)
*As a customer I want to see the room's seat map and select my seats so that I know where I will
sit and how much I will pay.*
- AC:
  - [ ] Selecting a screening time opens the seat map showing free and sold seats. [e2e]
  - [ ] `GET /screenings/{id}/seats` returns every seat of the room (row, number, `FREE`/`SOLD`);
        unknown screening returns 404. [unit, jpa, web]
  - [ ] Clicking a free seat selects it and clicking again deselects it; sold seats cannot be
        selected. [e2e]
  - [ ] The page shows the selected seats and the running total (price × seats). [e2e]
  - [ ] No more than 10 seats can be selected; the "Continue" button is disabled with 0 seats. [e2e]
- Implementation:
  - [ ] Seat map query, endpoint, seat selection page.

### 10. UC-09 Customer buys tickets (`feature/10-buy-tickets`)
*As a customer I want to pay for my selected seats with my email so that I get my tickets.*
- AC:
  - [ ] Entering a valid email and confirming creates the purchase and shows a confirmation page
        with the purchase id, movie, time, room, seats and total. [e2e]
  - [ ] `POST /purchases` returns 201 with the purchase and its tickets; total = screening price ×
        number of seats, computed with `BigDecimal`. [unit, web]
  - [ ] Invalid email, 0 or more than 10 seats, or repeated seats return 400. [web]
  - [ ] A seat outside the room returns 422. [unit]
  - [ ] Buying after the screening has started returns 422. [unit]
  - [ ] Buying a seat that is already sold returns 409; the UI shows the `ApiError` message and
        refreshes the seat map. [unit, jpa, e2e]
  - [ ] Two customers buying the same seat at the same time: exactly one succeeds and the other gets
        409. [it, concurrent threads with a `CountDownLatch`]
  - [ ] `GET /purchases/{id}` returns the purchase with its tickets; unknown id returns 404. [web, unit]
- Implementation:
  - [ ] Migration `V4__create_purchases_and_tickets.sql`, `Purchase` and `Ticket` entities.
  - [ ] `PurchaseService` with pessimistic lock on the screening (`SELECT … FOR UPDATE`); the unique
        constraint on tickets is the last safety net.
  - [ ] `PurchaseController`, checkout form and confirmation page.

### 11. Next steps (optional, to be refined into use cases before starting)
- [ ] UC Customer cancels a purchase (rules to define: deadline before the screening, partial or
      full cancellation, seats become free again).
- [ ] UC Manager signs in and uses an admin page (users and JWT security: `USER` buys, `ADMIN`
      manages movies, rooms and screenings).
- [ ] Technical: Docker image, deployment and CI/CD running `./mvnw verify` (same approach as
      `booking-api`).

## Verification

- Every task: green `./mvnw verify` before each commit, with every acceptance criterion covered by
  at least one test.
- Manual flow with `docker compose up -d` + `./mvnw spring-boot:run` (profile `dev`): open
  `http://localhost:8080`, change the day in the calendar, pick a screening, choose seats and buy;
  buying the same seat again must fail with 409 and refresh the seat map.
