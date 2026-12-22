# Development Guidelines and Risk Register

## Engineering rules
Use Java 21/Spring Boot 4.2 and React/Vite JavaScript. Keep domain rules in services, HTTP mapping in controllers and persistence in repositories. Public APIs use request/response DTOs, never entities. Add Flyway migrations for schema changes. Use BigDecimal and backend calculations for all money. Validate at boundaries; use transactions for checkout, membership and ledger writes. Document API changes. Keep modules cohesive and avoid microservices.

## Security and risks
- **JWT:** validate signature, issuer, audience and expiry; keep access tokens short-lived, protect refresh flow, rotate signing keys and never log tokens. Store signing secret outside repo.
- **Passwords:** BCrypt with suitable work factor; enforce safe password policy; never log or return hashes.
- **Authorization:** enforce role and resource ownership/membership in backend services. Do not trust client role, user ID or hidden UI controls.
- **Uploads:** allowlist formats, cap size, inspect content, randomize storage names, reject traversal, scan where available, store outside web root, authorize access and expire temporary files. The Phase 4 prototype processes uploads synchronously with configured limits. Move processing to a bounded worker before larger deployments.
- **Shared cart concurrency:** optimistic version or row locking, transaction boundaries, validate price/availability at checkout, reject stale updates clearly.
- **Financial calculations:** decimal arithmetic, explicit rounding policy, immutable checkout price snapshots, server-side recomputation, reconcile member contributions to total.
- **Duplicate orders:** idempotency key unique per actor, atomic group lock/checkout transition and unique order per group; retries return original result.
- **AI output:** provider timeout and size limits; schema validation, bounds and safe rendering; treat output as untrusted; preserve provenance and fallback when unavailable.
- **Personal data:** collect minimum necessary; role-scope access; retention/deletion policy, TLS, encrypted backups and audit sensitive operations. Avoid exposing individual feedback in aggregate partner views.
- **External availability:** timeouts, bounded retries/circuit protection, clearly label simulations and never imply live payment/delivery/restaurant integration.

## Configuration and dependencies
Planned stack dependencies only: React, Vite, Tailwind CSS, React Router, Axios, Recharts; Java 21, Spring Boot 4.2, Spring Security, JWT library, BCrypt, Spring Data JPA/Hibernate, PostgreSQL driver, Flyway, Maven; Docker Compose and Nginx at deployment. Testing: JUnit 5, Mockito, Spring Boot Test, Vitest and React Testing Library. Select exact compatible versions during implementation and commit lockfiles. No dependencies have been installed in Phase 0.

## Backend foundation commands

With Java 21 and Maven 3.9+ installed:

- `mvn -f backend/pom.xml test (Maven required; Maven Wrapper is not present because bootstrap downloads were blocked)`
- `mvn -f backend/pom.xml package`
- `mvn -f backend/pom.xml spring-boot:run`
- `docker compose config`
- `docker compose up --build`
- `curl http://localhost:8081/actuator/health`

The current context/health test uses H2 and disables Flyway for an isolated test. PostgreSQL/Flyway runtime verification requires the Docker service. Keep Hibernate `ddl-auto=validate`; database schema changes belong in Flyway migrations. V2/V3 add token revocation and campus/profile entities; continue to use additive migrations only.
## Spring Boot 4.2 notes

This project targets Spring Boot 4.2.0 and Java 21. Boot 4 requires the renamed `spring-boot-starter-webmvc` starter and the dedicated `spring-boot-starter-flyway` integration in addition to `flyway-database-postgresql`. The health integration test uses the Boot 4 `spring-boot-starter-webmvc-test` dependency and `org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc`. Flyway applies the versioned application migrations at PostgreSQL startup.

## PostgreSQL integration verification

Use the isolated MessMate Compose project for PostgreSQL verification:

1. `mvn -f backend/pom.xml clean verify` followed by `docker compose --project-name messmate build backend` and `docker compose --project-name messmate up -d backend`
2. `docker compose ps` and confirm `postgres` is healthy.
3. `docker compose logs backend` and confirm Flyway reports schema history initialization (V1 through V5 are applied).
4. `curl http://localhost:8081/actuator/health` should return `{"status":"UP"}`.
5. `docker compose exec postgres pg_isready -U messmate -d messmate` should report accepting connections.
6. Leave the named volumes intact.

Do not treat the H2 unit/integration test as PostgreSQL verification.

## Phase 3 authentication notes

Authentication uses a BCrypt password encoder and signed short-lived JWT in an HttpOnly, SameSite=Strict cookie. Set `JWT_SECRET` to base64 for at least 32 random bytes; set `JWT_COOKIE_SECURE=true` when HTTPS is used. `CORS_ALLOWED_ORIGIN` is exact and credentialed. Logout revokes a valid presented JWT by SHA-256 digest before removing the browser cookie. Automated auth tests use isolated H2 and do not touch the development PostgreSQL database.

## Backend Docker image build sequence

The backend Dockerfile copies the verified host artifact and does not resolve Maven dependencies during image build. From the repository root, run `mvn -f backend/pom.xml clean verify`; stop if it fails. Then run `docker compose --project-name messmate build backend`. Only after a successful build, start/update the backend with `docker compose --project-name messmate up -d backend`. This build-only stage does not recreate PostgreSQL or touch its volume. Re-run Maven verification after every backend code or dependency edit. `.dockerignore` allows only the executable backend JAR from `target/` into the image context.

## Phase 3 profile/security additions

Never edit applied V1. V2 stores revocation digests and expiry; V3 creates campus/hostel/preference schema and nullable user profile extensions. The CGC seed is user-provided, not independently verified. Hostels remain administrator-configured and no names are invented. The application excludes Boot's default `UserDetailsServiceAutoConfiguration`; cookie JWT remains the only application authentication path. Add tests for token expiry/revocation and safe profile DTOs when changing auth code. Phase 4 adds menus and local extraction. Radar and restaurant services remain unimplemented.
## Phase 4 development

V5 introduces weekly menu versions, meals, items, dietary tags, private uploads, extraction results and editable entries. Keep migrations additive. Menu drafts can be edited, published versions are immutable, and publishing a new version archives the prior one. Source descriptions and provenance must remain visible. Never treat demo placeholders as verified campus information.

The upload directory must be writable by the backend process and outside the frontend public directory. Configure MENU_STORAGE_DIRECTORY, MENU_MAX_FILE_BYTES, MENU_MAX_FILES, MENU_MAX_PAGES, MENU_MAX_FILE_SIZE, MENU_MAX_REQUEST_SIZE and MENU_OCR_COMMAND as needed. PDFBox reads digital text. Install Tesseract separately and configure its executable to enable OCR for images and scanned PDFs. A failed extraction retains the file and allows manual entry. Extraction is synchronous and the parser requires student review.

Verify with `mvn -f backend/pom.xml clean verify` and frontend test, lint and build commands. For Docker, rebuild the verified host JAR before building only the MessMate backend image. The menu upload volume is separate from the PostgreSQL volume.

# Radar recommendation providers

Keep provider selection in `RecommendationService` and SDK calls in
`SdkGeminiClient`. Provider output must reference supplied catalogue indices;
the backend resolves names and prices. Keep generated text bounded and render
it as plain text. Use mocked clients in tests and retain the rule-based fallback
for unavailable or invalid responses. Never include account identifiers in
model inputs or log raw provider errors.
