# Development Guidelines and Risk Register

## Engineering rules
Use Java 21/Spring Boot 3 and React/Vite JavaScript. Keep domain rules in services, HTTP mapping in controllers and persistence in repositories. Public APIs use request/response DTOs, never entities. Add Flyway migrations for schema changes. Use BigDecimal and backend calculations for all money. Validate at boundaries; use transactions for checkout, membership and ledger writes. Document API changes. Keep modules cohesive and avoid microservices.

## Security and risks
- **JWT:** validate signature, issuer, audience and expiry; keep access tokens short-lived, protect refresh flow, rotate signing keys and never log tokens. Store signing secret outside repo.
- **Passwords:** BCrypt with suitable work factor; enforce safe password policy; never log or return hashes.
- **Authorization:** enforce role and resource ownership/membership in backend services. Do not trust client role, user ID or hidden UI controls.
- **Uploads:** allowlist formats, cap size, inspect content, randomize storage names, reject traversal, scan where available, store outside web root, authorize access and expire temporary files. Do not parse arbitrary documents in request threads.
- **Shared cart concurrency:** optimistic version or row locking, transaction boundaries, validate price/availability at checkout, reject stale updates clearly.
- **Financial calculations:** decimal arithmetic, explicit rounding policy, immutable checkout price snapshots, server-side recomputation, reconcile member contributions to total.
- **Duplicate orders:** idempotency key unique per actor, atomic group lock/checkout transition and unique order per group; retries return original result.
- **AI output:** provider timeout and size limits; schema validation, bounds and safe rendering; treat output as untrusted; preserve provenance and fallback when unavailable.
- **Personal data:** collect minimum necessary; role-scope access; retention/deletion policy, TLS, encrypted backups and audit sensitive operations. Avoid exposing individual feedback in aggregate partner views.
- **External availability:** timeouts, bounded retries/circuit protection, clearly label simulations and never imply live payment/delivery/restaurant integration.

## Configuration and dependencies
Planned stack dependencies only: React, Vite, Tailwind CSS, React Router, Axios, Recharts; Java 21, Spring Boot 3, Spring Security, JWT library, BCrypt, Spring Data JPA/Hibernate, PostgreSQL driver, Flyway, Maven; Docker Compose and Nginx at deployment. Testing: JUnit 5, Mockito, Spring Boot Test, Vitest and React Testing Library. Select exact compatible versions during implementation and commit lockfiles. No dependencies have been installed in Phase 0.
