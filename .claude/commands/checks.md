---
description: Run the full Maven check (tests + Spotless + SpotBugs) and summarise what failed
argument-hint: "[test class, e.g. MovieServiceTest]"
---

Run the project checks. Input (optional): $ARGUMENTS

1. Check that Docker is running (`docker info`); Testcontainers tests need it. If it is not,
   say so and stop.
2. If a test class was given, run `./mvnw test -Dtest=$ARGUMENTS`; otherwise run
   `./mvnw verify`.
3. If it is green, answer in one line.
4. If it fails, group the failures:
   - **tests:** test name, the assertion message, and the production code most likely at fault;
   - **Spotless:** the files; propose running `./mvnw spotless:apply`;
   - **SpotBugs:** bug pattern, class and line, and how to fix it.
5. Propose fixes to the code, not to the tests, unless a test is clearly wrong. Do not change
   files until the user agrees.
