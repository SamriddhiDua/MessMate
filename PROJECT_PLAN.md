# Project Plan

## Product and scope
MessMate by The Mess Fixers is a hostel-focused food technology platform for affordable meal alternatives, collaborative ordering and budget awareness. The prototype will simulate ordering, payments, rider readiness and restaurant acceptance where live integrations are unavailable.

## Phase plan
0. Architecture and initialization — complete.
1. Frontend UI/UX foundation — complete.
2. Backend foundation — in progress; Phase 3 authentication/user management is being built on this foundation.
3. AI Mess-Gap Radar.
4. Group ordering and bill splitting.
5. Pocket-Money Mode.
6. Mess-Skip Signal.
7. Mess Wars.
8. Integration, testing and deployment.

Only the explicitly approved phase should be implemented. Phase 1 has not started.

## Delivery principles
Build a modular monolith backend and separately deployable React frontend. Use DTOs, migrations, backend-owned financial calculations, input validation, explicit simulation labels, and tests appropriate to implemented behavior. Keep provider credentials out of source control. Introduce no extra infrastructure or microservices without a demonstrated need.

## Phase 1 proposal
Establish Vite React app, Tailwind design tokens, mobile-first responsive shell and reusable navigation/components in the forest green, warm cream, lime, orange and charcoal palette. Use realistic labeled sample content and accessible states. Keep API integration and business behavior out until later phases. Verify build and UI behavior as part of that phase.
