# MessMate frontend

## Setup

```powershell
cd E:\Projects\MessMate\frontend
npm install
npm run dev
```

Vite prints the local URL (normally http://localhost:5173). Build with `npm run build`, lint with `npm run lint`, and run automated logic tests with `npm test`. This JavaScript project has no separate typecheck command.

## Routes

`/` landing · `/login` · `/register` · `/dashboard` · `/mess-radar` · `/group-orders` · `/pocket-money` · `/mess-wars` · `/design` component preview.

## Structure

`src/main.jsx` contains the app shell and feature screens. `src/logic.js` contains reusable route and interaction logic, `src/data.js` contains mock data, `src/SpendChart.jsx` is the lazily loaded chart, and `src/services/api.js` configures Axios without making requests. `src/style.css` contains tokens and responsive styling. `tests/phase1.test.js` checks route inventory and interaction logic.

## Scope

All data is sample data. Authentication does not create accounts or sessions. Radar does not call AI. Group joins do not create carts; group creation updates only local state. There are no live restaurant, order, payment, synchronization or reward redemption integrations.
