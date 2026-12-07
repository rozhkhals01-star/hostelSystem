# Team RBMA — Coding & Git Standard

## Java & Architecture Rules
* **Naming:** `PascalCase` for classes (`BookingService`), `camelCase` for methods and variables (`checkInGuest`), `UPPER_SNAKE_CASE` for constants (`MAX_RETENTION_MONTHS`).
* **Single Responsibility & Layers:** Keep controllers, services, repositories, and domain entities separated. No SQL queries inside controllers or views; no business logic inside repositories.
* **Clean Code:** No `System.out.println` debug prints or commented-out code in pull requests. Handle exceptions cleanly (never leave an empty `catch` block).
* **Security:** Never hardcode database passwords or secrets; use salted password hashes (`NFR-07`).

## Git & Pull Request Rules
* **Protected `main`:** Never commit or push feature code directly to `main`.
* **Branch Naming:** Always branch from an updated `main` using `feature/<short-name>` (e.g., `feature/db-schema`, `feature/login-auth`).
* **Commit Messages:** Start with a clear verb (`Add ...`, `Fix ...`, `Update ...`).
* **Pull Requests:** Every branch merges into `main` via a Pull Request reviewed and approved by another teammate.
