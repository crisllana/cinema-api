# cinema-api

Ticketing for a cinema: a REST API (Spring Boot 4.1, Java 21, MySQL 8) plus a static web UI where
customers browse the billboard by day, choose seats and buy tickets.

## Run locally

```bash
docker compose up -d          # MySQL 8
./mvnw spring-boot:run        # http://localhost:8080
./mvnw verify                 # tests (Testcontainers, needs Docker) + Spotless + SpotBugs
```

- Web UI: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- Health: `http://localhost:8080/actuator/health`

## API

> **Status: in progress.** Implemented so far: the movie catalogue (`GET`, `POST /movies`;
> `GET`, `PUT`, `DELETE /movies/{id}`), rooms (`GET`, `POST /rooms`) and screenings
> (`POST /screenings`, `GET /screenings/{id}`). The rest of this section is the API planned in
> [`TASKS.md`](TASKS.md) and is updated as each use case is delivered. For what is implemented,
> Swagger UI is the source of truth.

Conventions for every endpoint:

- JSON bodies with camelCase fields. Dates in ISO-8601 without offset, in the cinema time zone
  (`Europe/Madrid` by default): `2026-12-18`, `2026-12-18T20:30:00`. Prices as decimals (`8.50`).
- `200` read/update, `201` create (with a `Location` header), `204` delete.
- Lists are plain arrays; an empty result is `[]` with `200`, never `404`.
- `from` / `to` ranges are inclusive; missing, reversed or too long ranges return `400`.
- Withdrawn movies (soft-deleted) behave as missing (`404`) everywhere except when scheduling,
  where an inactive movie returns `422`.

### Errors

Every error returns the same body:

```json
{
  "timestamp": "2026-12-18T18:02:11",
  "status": 409,
  "error": "Conflict",
  "message": "Seat 5-7 is already sold",
  "path": "/purchases",
  "details": null
}
```

`details` is only filled for validation errors, with one message per invalid field:

```json
{
  "timestamp": "2026-12-18T18:02:11",
  "status": 400,
  "error": "Bad Request",
  "message": "Invalid input data",
  "path": "/movies",
  "details": { "title": "Title is required", "durationMinutes": "Duration must be positive" }
}
```

| Status | When |
|---|---|
| 400 | Malformed JSON, validation error (missing fields, invalid email, 0 or more than 10 seats, repeated seats), wrong parameter type |
| 404 | Resource not found, or no endpoint matches the URL |
| 405 | The endpoint exists but not for this HTTP method |
| 409 | Conflict: duplicate title/room name, overlapping screening, seat already sold, or the resource was changed by another request at the same time (reload and retry) |
| 422 | Business rule: screening in the past, inactive movie, seat outside the room, purchase after start |
| 500 | Unexpected error (logged on the server; no internal details are returned) |

Other standard HTTP errors (e.g. 415 Unsupported Media Type) keep their status code.

To choose between 409 and 422: if the request would succeed with different *existing data*, it
is 409; if it is well-formed but not allowed by a rule or *at this time*, it is 422. Messages are
in English, name the thing concerned and are safe to show in the UI (`Movie 12 not found`).

### Endpoints

| Method | Path | Description |
|---|---|---|
| GET | `/movies` | List active movies |
| GET | `/movies/{id}` | Get an active movie |
| POST | `/movies` | Create a movie |
| PUT | `/movies/{id}` | Update a movie |
| DELETE | `/movies/{id}` | Withdraw a movie (soft delete) |
| GET | `/movies/{id}/screenings?from=&to=` | Upcoming screenings of a movie |
| GET | `/rooms` | List rooms |
| POST | `/rooms` | Create a room |
| POST | `/screenings` | Schedule a screening |
| GET | `/screenings/{id}` | Screening details |
| GET | `/screenings/{id}/seats` | Seat map (free / sold) |
| GET | `/billboard?date=` | Movies and screenings for a day |
| GET | `/billboard/dates?from=&to=` | Days that have screenings |
| POST | `/purchases` | Buy tickets |
| GET | `/purchases/{id}` | Purchase with its tickets |

---

### Movies

**POST /movies** → `201 Created`

```json
{
  "title": "Dune: Part Two",
  "synopsis": "Paul Atreides unites with the Fremen...",
  "genre": "Science fiction",
  "durationMinutes": 166,
  "ageRating": "12",
  "posterUrl": "https://example.com/dune2.jpg"
}
```

Response: the movie with `id` and `"active": true`. Errors: `400` invalid fields, `409` duplicate title.

**GET /movies** → `200 OK`: array of active movies. **GET /movies/{id}** → `200` or `404`.

**PUT /movies/{id}** → `200 OK`, same body as POST. Errors: `400`, `404`, `409`.

**DELETE /movies/{id}** → `204 No Content`. The movie disappears from the API and billboard, but
is kept in the database. Errors: `404`, `409` if another request changed the movie at the same
time (reload and retry).

**GET /movies/{id}/screenings?from=2026-12-18&to=2026-12-31** → `200 OK`

Future screenings sorted by time. Default range: next 14 days. Error: `404` unknown or inactive movie.

```json
[
  { "id": 42, "roomId": 1, "roomName": "Room 1",
    "startTime": "2026-12-18T20:30:00", "endTime": "2026-12-18T23:31:00", "price": 8.50 }
]
```

### Rooms

**POST /rooms** → `201 Created`

```json
{ "name": "Room 1", "seatRows": 10, "seatsPerRow": 12 }
```

Response: the room with its `id`. Rows and seats per row must be positive and at most 30 and 40
by default; set the environment variables `CINEMA_MAX_SEAT_ROWS` and `CINEMA_MAX_SEATS_PER_ROW` to
change them without a code change (restart the app). Errors: `400` missing or invalid
fields, `409` duplicate name (case-insensitive). **GET /rooms** → `200 OK`: array of rooms sorted by
name.

### Screenings

**POST /screenings** → `201 Created`

```json
{ "movieId": 7, "roomId": 1, "startTime": "2026-12-18T20:30:00", "price": 8.50 }
```

`endTime` is calculated as start + movie duration + cleaning time: 15 minutes by default, set per
environment with the `CINEMA_CLEANING_MINUTES` environment variable. A screening may start exactly
when the previous one in the room ends (back-to-back), but not earlier. Times are scheduled to the
minute: seconds in `startTime` are dropped. The price must be positive with at most 2 decimals.

Errors: `400` missing fields or invalid price, `404` unknown movie or room, `409` overlaps another
screening in the same room, `422` start in the past or withdrawn movie.

**GET /screenings/{id}** → `200 OK`

```json
{
  "id": 42,
  "movie": { "id": 7, "title": "Dune: Part Two", "durationMinutes": 166 },
  "room": { "id": 1, "name": "Room 1" },
  "startTime": "2026-12-18T20:30:00",
  "endTime": "2026-12-18T23:31:00",
  "price": 8.50
}
```

Error: `404` unknown screening.

**GET /screenings/{id}/seats** → `200 OK`: every seat of the room. Error: `404`.

```json
{
  "screeningId": 42,
  "seatRows": 10,
  "seatsPerRow": 12,
  "seats": [
    { "row": 1, "number": 1, "status": "FREE" },
    { "row": 1, "number": 2, "status": "SOLD" }
  ]
}
```

### Billboard

**GET /billboard?date=2026-12-18** → `200 OK`

Active movies with screenings that day (default: today), sorted by title; screenings sorted by
time. For today, screenings that already started are excluded. Error: `400` invalid date.

```json
[
  {
    "movie": { "id": 7, "title": "Dune: Part Two", "ageRating": "12",
               "durationMinutes": 166, "posterUrl": "https://example.com/dune2.jpg" },
    "screenings": [
      { "id": 42, "roomName": "Room 1", "startTime": "2026-12-18T20:30:00", "price": 8.50 }
    ]
  }
]
```

**GET /billboard/dates?from=2026-12-01&to=2026-12-31** → `200 OK`

```json
["2026-12-18", "2026-12-19", "2026-12-21"]
```

Errors: `400` missing `from`/`to`, `from` after `to`, or a range longer than 62 days.

### Purchases

**POST /purchases** → `201 Created`

```json
{
  "screeningId": 42,
  "buyerEmail": "customer@example.com",
  "seats": [ { "row": 5, "number": 7 }, { "row": 5, "number": 8 } ]
}
```

```json
{
  "id": 1001,
  "screeningId": 42,
  "buyerEmail": "customer@example.com",
  "totalPrice": 17.00,
  "createdAt": "2026-12-18T18:02:11",
  "tickets": [
    { "id": 1, "row": 5, "number": 7, "price": 8.50 },
    { "id": 2, "row": 5, "number": 8, "price": 8.50 }
  ]
}
```

Rules: 1 to 10 seats, no repeats, total = price × seats.
Errors: `400` invalid email / seat count / repeated seats, `404` unknown screening, `409` a seat is
already sold, `422` seat outside the room or screening already started.

**GET /purchases/{id}** → `200 OK`, same body as above. Error: `404`.
