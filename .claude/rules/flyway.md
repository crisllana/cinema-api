---
paths:
  - "src/main/resources/db/migration/**"
---

# Schema changes with Flyway

Flyway owns the schema. Hibernate runs with `ddl-auto=validate`: it only checks that the entities
match the tables, so every entity change needs a migration.

## Migration constraints

- **File name:** `V<n>__<description>.sql` with the next free number and a snake_case
  description, e.g. `V1__create_movies.sql`. Planned numbers are listed in `TASKS.md`; if one is
  already taken, use the next free one.
- **Migrations are immutable** once merged into `main`: Flyway checks their checksums. To change
  something, add a new migration.
- Write plain MySQL 8 SQL. Tables and columns in English and snake_case, plural table names
  (`movies`, `screenings`), `id BIGINT AUTO_INCREMENT PRIMARY KEY`.
- Money columns are `DECIMAL(10, 2)`; times are `DATETIME` in the cinema time zone.
- Declare the integrity rules in the database, not only in Java: `NOT NULL`, foreign keys, and
  the unique constraints from the domain model in `TASKS.md` (movie title, room name, one ticket
  per seat and screening).
- Add the indexes the queries need in the same migration (e.g. `(room_id, start_time, end_time)`
  on `screenings` for the overlap check).
- No demo or sample data in migrations: demo data is loaded only with the `dev` profile.
