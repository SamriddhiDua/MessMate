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
