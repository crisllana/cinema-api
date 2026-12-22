# cinema-api

Spring Boot 4.1 / Java 21 service: a REST API plus a static web UI for selling cinema tickets.
What to build and the acceptance criteria are in `TASKS.md`; the API contract is in `README.md`.

## Rules

- Never commit secrets or real customer emails, not even in tests. The credentials in
  `compose.yaml` and `application.properties` are for the local database only.
- Never push to `main` directly and never force-push a shared branch.

## Commands

Always use the wrapper (`./mvnw`). Tests use Testcontainers, so Docker must be running.

| Task | Command |
|---|---|
| Local database | `docker compose up -d` |
| Run the app | `./mvnw spring-boot:run` (port 8080, Swagger UI at `/swagger-ui.html`) |
| One test class | `./mvnw test -Dtest=GlobalExceptionHandlerTest` |
| Fix formatting | `./mvnw spotless:apply` |
| Full check | `./mvnw verify` (tests + Spotless + SpotBugs), or `/checks` for a summary of failures |

## Before committing

- Every behaviour change comes with tests, and every acceptance criterion in `TASKS.md` has a
  test at each layer in its brackets.
- `./mvnw verify` is green. When a test fails, fix the code, not the test, unless the test is
  wrong; then say so in the PR.

## Git and pull requests

- One branch per task, named as in `TASKS.md` (`feature/2-manage-movies`). A task shipped in
  several PRs adds the item (`feature/1-error-handling`); work outside the tasks uses
  `feature/0-<description>`.
- Atomic conventional commits: `feat:`, `fix:`, `docs:`, `test:`, `refactor:`, `build:`, `chore:`.
- PR against `main`: title matching the task; description with a summary, how it was tested and
  anything a reviewer should look at. Tick the finished items in `TASKS.md` in the same PR.
- `gh` is not installed on this machine: open PRs with the GitHub MCP tools.
