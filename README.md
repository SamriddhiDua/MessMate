# MessMate by The Mess Fixers

The Phase 1 JavaScript frontend is in `frontend/`.

## Installation and startup

```powershell
cd E:\Projects\MessMate\frontend
npm install
npm run dev -- --host 127.0.0.1
```

Vite serves the app at http://127.0.0.1:5173/ by default. Build with `npm run build`; lint with `npm run lint`. This project uses JavaScript, not TypeScript, and has no separate typecheck command.

## Routes

- `/` landing
- `/login`, `/register` authentication previews
- `/dashboard`
- `/mess-radar`
- `/group-orders`
- `/pocket-money`
- `/mess-wars`
- `/design` component preview

## Project structure

`src/main.jsx` contains the app shell and route screens, `src/style.css` contains design tokens and responsive styling, `src/data.js` contains mock hostel data, `src/SpendChart.jsx` contains the lazily loaded Recharts visualization, and `src/services/api.js` configures Axios for later use without making requests. Vite and ESLint configuration are at the frontend root.

## Scope and limitations

Data and actions are demos. Authentication does not create accounts or sessions. Radar does not call AI. Group joins do not create carts; local group creation does not place orders. Payments, restaurant integrations, live synchronization, and reward redemption are not implemented. Dependency audit requires network access to npm's advisory service.
## Phase 2 status

Phase 1 frontend foundation is complete and committed. Phase 2 backend foundation is in progress on `feature/phase-2-backend`; no business modules, auth, or database tables are implemented yet.

## Backend foundation

Java 21 / Spring Boot 3.5, Maven, PostgreSQL 16, Flyway and Actuator health are configured under `backend/`. Start PostgreSQL and the backend with `docker compose up --build`; health is available at `http://localhost:8080/actuator/health`. Set local values in `.env` from `.env.example` first. Never commit `.env`.

For local source execution, install Maven 3.9+ and run `mvn -f backend/pom.xml spring-boot:run`; run tests with `mvn -f backend/pom.xml test (requires Maven 3.6.3+)`. Maven is not installed in the current environment, and a Maven Wrapper was not generated because its bootstrap artifacts could not be reliably obtained here. V1 is the original users migration; additive V2 and V3 migrations add token revocation and student campus/profile schema.

The frontend remains separately runnable from `frontend/` with `npm install` and `npm run dev`.
## Backend tool availability

The backend foundation uses Spring Boot 4.2.0 on Java 21. The current environment has Java 21 but no global Maven installation. Maven Wrapper bootstrap was attempted, but the required official wrapper distribution/JAR could not be obtained because DNS resolution to Maven Central and GitHub failed (`Could not resolve host`). No fake wrapper files were added. Install Maven 3.6.3+ for local Maven commands, or run the Docker build in an environment with Docker available. Docker CLI is present but the daemon is not running here.
# MessMate authentication setup

The frontend sends credentialed requests to `http://localhost:8081/api/v1` by default. Override `VITE_API_BASE_URL` in the frontend process if the API uses another URL. The backend allows the configured `CORS_ALLOWED_ORIGIN` (default `http://localhost:5173`). Do not put credentials or JWT signing secrets in frontend variables.

Create a root `.env` from `.env.example` and replace `JWT_SECRET` with a cryptographically random base64 value (PowerShell: `[Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))`). Set `JWT_COOKIE_SECURE=true` behind HTTPS. Registration/login issue a 15-minute HttpOnly SameSite=Strict cookie. Logout revokes a valid presented JWT by digest before clearing the cookie.

`POST /api/v1/auth/register` accepts full name, email, password, campusId, hostelId, optional roomNumber, monthlyFoodBudgetInr, dietaryPreference, foodLikes, foodDislikes, and mealNotificationsEnabled. See API_DOCUMENTATION.md for the current response shape.

`POST /api/v1/auth/login` accepts `{ "email": "aarav@example.com", "password": "..." }`, returns `200` with the same user shape and sets the cookie. `GET /api/v1/auth/me` returns `{ "user": { ... } }` when authenticated; otherwise `401`. `POST /api/v1/auth/logout` clears the cookie and returns `204`. Duplicate email returns `409`; validation returns `400`.

Run backend tests with `mvn -f backend/pom.xml test` (Maven required). Tests use H2 and do not connect to the persistent development database. Frontend automated tests: `cd frontend; npm test`. This slice implements authentication only; other product modules remain mock-only.

Phase 3 adds persistent student registration and login on /api/v1/auth/*. Backend build and test commands require Maven; the current checkout has no Maven Wrapper. Run the frontend with cd frontend; npm run dev and backend/DB using docker compose --project-name messmate up --build after creating the root .env. Do not reuse the sample JWT secret in a deployed environment.
## Build and run the backend image

The Dockerfile deliberately packages the host-verified executable JAR; it does not run Maven in Docker. Always build and verify the JAR first, then build the isolated MessMate backend image:

```powershell
cd E:\Projects\MessMate
mvn -f backend/pom.xml clean verify
if ($LASTEXITCODE -ne 0) { throw "Backend verification failed; image build cancelled." }
docker compose --project-name messmate build backend
```

Then start/update only the MessMate backend service (PostgreSQL remains managed by the same Compose project):

```powershell
docker compose --project-name messmate up -d backend
```

`backend/.dockerignore` includes only `target/messmate-backend-0.1.0-SNAPSHOT.jar` from Maven output. The runtime remains Java 21, non-root UID 10001, container port 8080, with the existing entrypoint. Compose host port mappings are unchanged. Run the Maven verification again after every backend source or dependency change to prevent packaging a stale JAR.

## Authentication and campus profile

Phase 3 registration now requires a configured campus and hostel, monthly INR food budget, dietary preference, normalized likes/dislikes, and an optional meal-notification flag. `GET /api/v1/campuses` and `GET /api/v1/campuses/{id}/hostels` feed the registration form. Admins can add hostels with `POST /api/v1/campuses/{id}/hostels`; no official CGC hostel names are preloaded. The seeded CGC Landran address is labelled user-provided and unverified.

`GET` and `PUT /api/v1/auth/me` read/update a student's profile. Logout revokes valid presented JWTs using a stored SHA-256 digest before clearing the cookie; raw JWTs are not stored. V2 and V3 are additive; V1 is unchanged. Existing users remain intact and can complete missing profile fields through the profile page.

The menu-management, OCR/upload, feedback/radar and restaurant catalogue parts of the larger prototype brief remain unimplemented. There is no Swiggy integration, live ordering, delivery, or payment.