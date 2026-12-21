# REST API Inventory (planned)

Prefix `/api/v1`; request/response bodies are DTOs. Auth column means access JWT required; roles/scope further restrict access. Common responses include `400` validation, `401` unauthenticated, `403` unauthorized, `404` missing, `409` conflict, `429` throttled. This is an initial contract inventory, not implemented endpoints.

| Method | URL | Purpose | Auth | Request → response |
|---|---|---|---|---|
| POST | `/auth/register` | Register student | No | credentials/profile → user summary |
| POST | `/auth/login` | Authenticate | No | email/password → access token + user |
| GET | `/users/me` | Current profile | Yes | — → profile |
| PATCH | `/users/me` | Update profile | Yes | profile fields → profile |
| GET | `/hostels` | Browse hostels | Yes | college filter → paged hostels |
| POST | `/menus` | Create menu | Admin | menu DTO → menu |
| POST | `/menus/import` | Upload menu source | Admin | multipart file → import status |
| GET | `/menus/upcoming` | Upcoming hostel menu | Yes | date/hostel → menu DTO |
| POST | `/menus/{menuId}/feedback` | Submit meal rating | Student | rating/comment → feedback |
| POST | `/mess-gap/analyses` | Analyze menu/preferences | Student | menu ID/preferences → analysis + recommendations |
| GET | `/restaurants` | Browse partners | Yes | location/filter/page → restaurants |
| GET | `/restaurants/{id}/items` | Browse catalog | Yes | — → available items |
| POST | `/group-orders` | Create shared order | Student | restaurant/expiry → group + invite code |
| POST | `/group-orders/join` | Join by invite code | Student | code → membership |
| GET | `/group-orders/{id}` | Shared cart/status | Member | — → group snapshot |
| POST | `/group-orders/{id}/items` | Add cart item | Member | item ID/quantity → cart line |
| PATCH | `/group-orders/{id}/items/{itemId}` | Change quantity | Owner | quantity → cart line |
| DELETE | `/group-orders/{id}/items/{itemId}` | Remove cart item | Owner | — → result |
| POST | `/group-orders/{id}/checkout` | Lock and simulate order | Owner | idempotency key → order + split |
| GET | `/budgets/me` | Read monthly budget | Student | month → budget + spend summary |
| PUT | `/budgets/me/{month}` | Set monthly budget | Student | amount → budget |
| GET | `/expenses/me` | List spending | Student | date range/page → expenses + totals |
| GET | `/forecasts` | Demand estimate | Partner/Admin | meal window/date → forecast with provenance |
| POST | `/preparation-signals` | Acknowledge preparation | Partner | forecast/state → signal |
| GET | `/mess-wars/leaderboard` | Hostel rankings | Yes | period → leaderboard |
| GET | `/mess-wars/me` | Student achievements/rewards | Student | — → summary |
| GET | `/notifications` | List notifications | Yes | page → notifications |
| PATCH | `/notifications/{id}/read` | Mark read | Owner | — → notification |
| GET | `/admin/overview` | Operations summary | Admin | — → aggregate |

Use decimal strings for money, UTC timestamps and consistent error envelope. Restrict uploaded types/size and return opaque upload references. No endpoint is implemented in Phase 0.

## Foundation endpoint

| Method | URL | Purpose | Auth |
|---|---|---|---|
| GET | `/actuator/health` | Spring application and configured database health | No |

Actuator exposes only `health`; health component details are hidden. The endpoint uses Spring Boot's standard response. No business API routes are implemented in Phase 2 foundation yet.

## Authentication and campus profile (implemented)

| Method | Endpoint | Access | Result |
|---|---|---|---|
| POST | `/api/v1/auth/register` | Public | Validated profile, BCrypt password hash, HttpOnly JWT cookie |
| POST | `/api/v1/auth/login` | Public | Authenticated public profile and cookie |
| GET | `/api/v1/auth/me` | Student | Safe profile including campus, hostel, budget, diet, food likes/dislikes and notification preference |
| PUT | `/api/v1/auth/me` | Student | Update profile and normalized preference rows |
| POST | `/api/v1/auth/logout` | Public | Revoke a presented valid token by SHA-256 hash, then clear cookie |
| GET | `/api/v1/campuses` | Public | Campus list with data provenance |
| GET | `/api/v1/campuses/{campusId}/hostels` | Public | Active, configured hostel choices |
| POST | `/api/v1/campuses/{campusId}/hostels` | Admin | Add a configured hostel with category and provenance |

Registration requires `campusId`, `hostelId`, `monthlyFoodBudgetInr`, `dietaryPreference`, `foodLikes`, `foodDislikes`, and `mealNotificationsEnabled` in addition to name, email, password, and optional room number. CGC Landran's supplied name/address are tagged `USER_PROVIDED_INFORMATION`, not independently verified. No official hostel names are seeded; an administrator must add records. Existing user rows are preserved by additive V2/V3 migrations and the new profile columns are nullable for existing accounts.

Logout revocation stores only a SHA-256 token digest and expiry. Expired JWTs fail signature/expiry parsing; a scheduled cleanup removes expired revocation entries every six hours. Authentication uses a stateless cookie and no generated in-memory user service. Menus, OCR, feedback/radar and restaurant catalogue are not implemented by these endpoints.