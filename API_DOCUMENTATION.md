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
