# Architecture

## System overview

```mermaid
flowchart LR
  Student[Student browser] --> Web[React + Vite frontend]
  Partner[Restaurant partner browser] --> Web
  Admin[Admin browser] --> Web
  Web -->|HTTPS JSON REST| API[Spring Boot modular monolith]
  API --> DB[(PostgreSQL 16)]
  API --> AI[AI provider adapter]
  API --> Sim[Order, payment and rider simulators]
```

Frontend and backend deploy separately. Nginx can serve the built frontend and route API traffic in deployment. Keep one backend deployment and database initially.

## Frontend
Organize by shared app infrastructure and product feature. React Router owns routes; Axios uses a centralized API client; reusable components implement design tokens and accessible states. Recharts is reserved for meaningful data views. Feature folders own their screens and local UI; API calls go through service modules. Do not treat client values as authoritative for permissions, budgets or money.

## Backend modules
Each module owns its domain services, DTOs, persistence, and endpoints. Modules: auth (identity/session), user (profiles), hostel (colleges/hostels/blocks), menu (mess menus/items/feedback), messgap (analysis/recommendation), restaurant (partners/catalog), grouporder (groups/members/carts/orders), budget (budgets/expenses), forecasting (demand/preparation signals), messwars (scores/challenges/achievements/rewards), notification, admin, common (errors/validation/audit primitives), config (security/JPA/provider wiring). Controllers translate HTTP; services enforce rules; repositories access persistence. Cross-module calls use services and IDs rather than exposing entities.

## API conventions
Version under `/api/v1`; JSON; ISO-8601 UTC timestamps; UUID identifiers; decimal monetary values represented as decimal strings in JSON; pagination via `page`, `size`, `sort`; consistent error object with code, message, field details and trace ID. DTOs only. Authenticated endpoints derive actor identity from the security context. Use idempotency keys for order creation and stable error statuses.

## AI
`MessGapAnalyzer` domain interface selects configured provider adapter or deterministic rule-based fallback. Configuration: `AI_PROVIDER`, `AI_API_KEY`, `AI_MODEL`, `AI_BASE_URL`. Provider output is constrained to a versioned JSON schema, parsed and validated for ranges, references and safe text before use. Persist provenance: actual feedback, individual preference, historical data and model interpretation remain distinguishable. No credentials means fallback. Never label estimates as measured facts.

## Security
Spring Security is the enforcement point: short-lived signed JWT access tokens, BCrypt password hashes, role and resource-scope checks, validated inputs, safe CORS and rate limits at the edge. See security risks in `DEVELOPMENT_GUIDELINES.md`.
