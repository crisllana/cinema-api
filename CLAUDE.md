# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Commands

Spring Boot 4.1 / Java 21, built with the Maven wrapper:

- Run the app: `./mvnw spring-boot:run` (port 8080; Swagger UI via springdoc at `/swagger-ui.html`)
- Build: `./mvnw clean package`
- All tests: `./mvnw test`

## Git Workflow

When completing tasks:
1. Create a new branch named feature/<task-number>-<brief-description> before starting work
2. Make atomic commits with conventional commit messages:
    - feat: for new features
    - fix: for bug fixes
    - docs: for documentation
    - test: for tests
    - refactor: for refactoring
3. After completing a task, create a pull request with:
     - A descriptive title matching the task
     - A summary of changes made
     - Any testing notes or considerations
     - Mark task or subtask as completed in the TASK.md file 

## Testing requirements
Before commiting any code:
1. Write unit tests for new functionality
2. Run the full test suite
3. If tests fail:
   - Analyze the failure output
   - Fix the code (no the tests, unless the tests are incorrect)
4. Re-run the tests until all pass