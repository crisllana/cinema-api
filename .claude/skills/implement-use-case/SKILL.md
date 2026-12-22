---
name: implement-use-case
description: Implement a use case from TASKS.md as a vertical slice - migration, entity, repository, service, controller, UI and tests for every acceptance criterion. Use when asked to start or continue a numbered task (e.g. "do task 2", "implement UC-03").
---

# Implement a use case

1. Read the task in `TASKS.md` (user story, acceptance criteria, implementation list) and the
   matching endpoints in `README.md`. If a task it depends on is not done on `main` (screenings
   need movies and rooms), stop and say so.
2. Create the task's branch from up-to-date `main`: `git switch -c feature/<n>-<description> origin/main`.
3. Build bottom-up, one small commit per step with its tests:
   1. Flyway migration;
   2. entity and repository in `com.cinema.api.<feature>`;
   3. service with the business rules;
   4. controller and request/response records;
   5. UI, for customer use cases only.
4. Go through the acceptance criteria one by one: each needs a test at **every** layer in its
   brackets (`[unit, jpa]` means a service test and a repository test).
5. `./mvnw verify` green, then update `README.md` (drop "planned" for what now exists), tick the
   items in `TASKS.md` and open the PR as described in `CLAUDE.md`.
6. Before opening the PR, ask the `reviewer` agent to check the changed files against the task.
