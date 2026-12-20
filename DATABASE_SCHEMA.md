# Database Schema Plan

PostgreSQL 16; UUID primary keys, `created_at`/`updated_at` timestamptz, foreign keys and Flyway migrations. Monetary values use `numeric(12,2)` and Java `BigDecimal`. This is a planning model, not a migration.

```mermaid
erDiagram
 COLLEGE ||--o{ HOSTEL : contains
 HOSTEL ||--o{ HOSTEL_BLOCK : has
 USERS ||--o| STUDENT_PROFILE : student
 USERS ||--o| RESTAURANT : partner
 COLLEGE ||--o{ STUDENT_PROFILE : enrolls
 HOSTEL ||--o{ STUDENT_PROFILE : houses
 USERS ||--o{ MESS_MENU : creates
 HOSTEL ||--o{ MESS_MENU : publishes
 MESS_MENU ||--o{ MENU_ITEM : contains
 USERS ||--o{ MEAL_FEEDBACK : submits
 MENU_ITEM ||--o{ MEAL_FEEDBACK : receives
 USERS ||--o{ MESS_GAP_ANALYSIS : requests
 MESS_MENU ||--o{ MESS_GAP_ANALYSIS : analyzes
 MESS_GAP_ANALYSIS ||--o{ FOOD_RECOMMENDATION : yields
 RESTAURANT ||--o{ RESTAURANT_MENU_ITEM : offers
 USERS ||--o{ GROUP_ORDER : creates
 GROUP_ORDER ||--o{ GROUP_ORDER_MEMBER : includes
 USERS ||--o{ GROUP_ORDER_MEMBER : joins
 GROUP_ORDER ||--o{ CART_ITEM : contains
 GROUP_ORDER ||--o| CUSTOMER_ORDER : places
 CUSTOMER_ORDER ||--o{ ORDER_ITEM : contains
 USERS ||--o{ MONTHLY_BUDGET : sets
 MONTHLY_BUDGET ||--o{ EXPENSE : records
 HOSTEL ||--o{ DEMAND_FORECAST : scopes
 RESTAURANT ||--o{ PREPARATION_SIGNAL : receives
 HOSTEL ||--o{ HOSTEL_SCORE : ranks
 HOSTEL ||--o{ CHALLENGE : competes
 USERS ||--o{ ACHIEVEMENT : earns
 USERS ||--o{ REWARD : receives
 USERS ||--o{ NOTIFICATION : gets
```

## Tables and core attributes
`users(id, email, password_hash, role, status)` unique normalized email. `student_profiles(user_id PK/FK, college_id FK, hostel_id FK, block_id nullable FK, display_name, preferences jsonb)`; profile links are optional only where onboarding permits and must be validated against hostel/college.

`colleges(id, name, code UNIQUE)`, `hostels(id, college_id FK, name)`, `hostel_blocks(id, hostel_id FK, name)`; unique `(college_id,name)`, `(hostel_id,name)`.

`mess_menus(id, hostel_id FK, author_id FK, week_start, status, source_kind, source_uri nullable)` unique `(hostel_id,week_start)`. `menu_items(id, menu_id FK, meal_window, name, description nullable)` indexed `(menu_id,meal_window)`. `meal_feedback(id, menu_item_id FK, user_id FK, rating, comment nullable, created_at)` unique `(menu_item_id,user_id)` for one current rating, indexed by item/time.

`mess_gap_analyses(id, user_id FK, menu_id FK, score numeric(5,2), provenance jsonb, engine, created_at)` indexed `(user_id,created_at)`. `food_recommendations(id, analysis_id FK, restaurant_menu_item_id FK, rationale, estimated_price numeric(12,2))`.

`restaurants(id, partner_user_id FK UNIQUE, name, address, active)`. `restaurant_menu_items(id, restaurant_id FK, name, description, price numeric(12,2), available)` indexed `(restaurant_id,available)`.

`group_orders(id, host_user_id FK, invite_code UNIQUE, status, version, expires_at)`. `group_order_members(id, group_order_id FK, user_id FK, joined_at, status)` unique `(group_order_id,user_id)`. `cart_items(id, group_order_id FK, member_id FK, restaurant_menu_item_id FK, quantity, unit_price numeric(12,2))`. Use optimistic versioning and transactionally validate membership, availability and price. `orders(id, group_order_id FK UNIQUE, idempotency_key, status, subtotal/delivery_fee/total numeric(12,2), simulation_state)` unique `(host_user_id,idempotency_key)`; add host_user_id. `order_items(id, order_id FK, member_id FK, menu_item_name, quantity, unit_price, line_total numeric(12,2))` snapshot price/name to preserve ledger.

`monthly_budgets(id, user_id FK, month, amount numeric(12,2))` unique `(user_id,month)`. `expenses(id, user_id FK, order_id nullable FK, amount numeric(12,2), category, occurred_at)` indexed `(user_id,occurred_at)`.

`demand_forecasts(id, hostel_id FK, restaurant_id FK nullable, meal_window, forecast_for, estimated_orders, provenance)` indexed `(hostel_id,forecast_for)`. `preparation_signals(id, restaurant_id FK, forecast_id nullable FK, state, acknowledged_at)`.

`hostel_scores(id, hostel_id FK, period_start, points)` unique `(hostel_id,period_start)`. `achievements(id, code UNIQUE, name, description)` plus user-achievement join with unique `(user_id,achievement_id)`. `rewards(id, user_id FK, code, status, expires_at)` unique code. `challenges(id, period_start, period_end, status)` plus hostel participation join unique `(challenge_id,hostel_id)`. `notifications(id, user_id FK, kind, payload jsonb, read_at)` indexed `(user_id,created_at)`.

Use check constraints for positive prices/quantities, rating and score bounds, valid budget amounts and coherent date ranges; unique constraints for identity, membership, per-period records and idempotency. Add indexes to foreign keys and frequent user/status/time lookups. Review jsonb fields before relying on them for relational integrity.
