---
paths:
  - "src/test/**"
---

# Tests

Acceptance criteria in `TASKS.md` name the layer in brackets. Copy the setup from the existing
tests (`error/GlobalExceptionHandlerTest`, `config/ClockConfigTest`,
`config/ApiDocsAndHealthTest`) rather than from memory.

| Tag | Setup |
|---|---|
| `[unit]` | Plain JUnit + Mockito, the service built with `new` and a `Clock.fixed(...)` |
| `[web]` | `@WebMvcTest` + `@MockitoBean` + `@Import(FixedClockConfiguration.class)` (the error handler needs a `Clock`) |
| `[jpa]` | `@DataJpaTest` + `@Import(TestcontainersConfiguration.class)`: real MySQL, never H2 |
| `[it]` | `@SpringBootTest` + `TestcontainersConfiguration`, **not** `@Transactional` |
| `[e2e]` | Not set up yet (task 6): `@SpringBootTest(webEnvironment = RANDOM_PORT)` + a browser; locate elements by role or text |

- Names: `method_scenario_expectedResult` (`purchase_seatAlreadySold_throwsConflict`).
  Assertions with AssertJ.
- Dates relative to the fixed "now" of `FixedClockConfiguration` (2026-12-18 18:00, Madrid).
- Fake emails only (`customer@example.com`).
- Concurrency (`[it]`): start the competing calls together with a `CountDownLatch` and assert that
  exactly one succeeds; clean the tables in `@AfterEach`.
- Each new `@SpringBootTest` configuration starts another MySQL container (about a minute):
  reuse an existing one where possible.
- Not yet verified: whether `[jpa]` needs `@AutoConfigureTestDatabase(replace = NONE)` to keep
  the Testcontainers database. The first `[jpa]` test settles it; update this line then.
