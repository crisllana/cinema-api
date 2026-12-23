---
paths:
  - "src/main/resources/static/**"
---

# Web UI

Applies to the customer web UI in `src/main/resources/static/`. Spring
Boot serves these files as they are at `http://localhost:8080`.

- **No build step.** Plain HTML, CSS and JavaScript (ES modules); no npm, bundler or framework.
  A file you save here is what the browser runs.
- **The UI only talks to the REST API** with `fetch`, using the same endpoints documented in
  `README.md`. It never needs an endpoint that external clients could not use; if a page needs
  new data, add it to the API first.
- **Errors:** when a call fails, show the `message` field of the `ApiError` body to the customer
  (e.g. "Seat 5-7 is already sold") and refresh the data that may have changed (the seat map
  after a 409). Never show stack traces or raw JSON.
- **Dates and prices** come from the API already in the cinema time zone; display them as they
  are, without converting with the browser's time zone.
- **Texts in English.** Build content with `textContent` or DOM methods, not `innerHTML` with
  API data (movie titles and synopses are user-entered).
- Use semantic elements and accessible names (`<button>`, `aria-label`) so the browser (E2E) tests
  can find elements by role or text.
