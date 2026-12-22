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

`src/main.jsx` contains the app shell and route screens, `src/style.css` contains design tokens and responsive styling, `src/data.js` contains mock hostel data, `src/SpendChart.jsx` contains the lazily loaded Recharts visualization, and `src/services/api.js` configures the credentialed Axios client. Vite and ESLint configuration are at the frontend root.

## Scope and limitations

Authentication and campus profiles use the backend. Phase 4 menus and uploads use persistent records. Other product screens retain demo data. Radar can request Gemini recommendations when enabled and falls back to local rules. Group joins do not create carts; local group creation does not place orders. Payments, restaurant integrations, live synchronization, and reward redemption are not implemented. Dependency audit requires network access to npm's advisory service.
## Phase 2 status

The backend supports authentication, campus profiles and Phase 4 menu management. Other product modules remain frontend demonstrations.

## Backend foundation

Java 21, Spring Boot 4.2, Maven, PostgreSQL 16, Flyway and Actuator health are configured under `backend/`. Set local values in `.env` from `.env.example` first. Never commit `.env`. With the example host port, health is at http://localhost:8081/actuator/health. Build the host JAR before building the Compose backend image.

For local source execution, install Maven 3.9+ and run `mvn -f backend/pom.xml spring-boot:run`; run tests with `mvn -f backend/pom.xml test (requires Maven 3.6.3+)`. Maven is not installed in the current environment, and a Maven Wrapper was not generated because its bootstrap artifacts could not be reliably obtained here. V1 is the original users migration; additive V2 and V3 migrations add token revocation and student campus/profile schema.

The frontend remains separately runnable from `frontend/` with `npm install` and `npm run dev`.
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

Radar and the simulated restaurant catalogue use backend records; Gemini recommendations are optional. There is no Swiggy integration, live ordering, delivery, or payment.
## Phase 4 weekly menus and private uploads

The weekly menu, upload history, preview and administrator editor are available at `/weekly-menu`, `/menu-upload`, `/menu-history`, `/menu-uploads/:id` and `/menu-admin`. Sign in first. Administrators create a draft, add meals and items, save, then publish. Copy a version to make a new draft. Published versions remain available in history.

V5 seeds an illustrative week labelled DEMO_DATA. It contains placeholders and has no official CGC menu status. Replace it with sourced entries through the editor. No hostel building names are seeded.

Uploads are stored in `MENU_STORAGE_DIRECTORY` outside the frontend. The Compose backend uses its own `messmate-menu-uploads` volume. Defaults are 10 MB per file, five files per request and ten PDF pages. Digital PDFs use PDFBox. Scanned PDFs and images require the local `tesseract` executable configured by `MENU_OCR_COMMAND`. The default runtime image does not include Tesseract. If OCR is unavailable, the upload remains available for manual correction and confirmation. Processing runs synchronously in this prototype.

Run `mvn -f backend/pom.xml clean verify` before `docker compose --project-name messmate build backend`, then `docker compose --project-name messmate up -d backend`. Run frontend checks from `frontend` with `npm test`, `npm run lint` and `npm run build`.

# Gemini Radar recommendations

Radar offers an optional **Explain this meal** action. The backend uses the Google
Gen AI Java SDK 1.65.0 for structured recommendations when configured. The existing
rule-based engine remains available when Gemini is disabled, missing a key,
rate-limited, times out or returns an invalid response.

For local use, set these values in your own root `.env` file and rebuild the
backend image after running the Maven verification described below.

```dotenv
GEMINI_API_KEY=your-google-ai-studio-key
GEMINI_MODEL=gemini-3.5-flash-lite
GEMINI_ENABLED=true
GEMINI_TIMEOUT_SECONDS=8
```

Leave `GEMINI_ENABLED=false` to avoid external requests. Requests are generated
on demand from meal and preference data, with bounded timeouts and a short
per-student cache. The model receives no account email or room number.
Model availability depends on your Google project. No real ordering, payment
or Swiggy integration is provided.
