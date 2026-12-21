# MessMate — by The Mess Fixers

**Making hostel food smarter, more affordable, and more social.**

MessMate is a campus-focused food decision and group-ordering platform designed to help hostel students discover alternatives to repetitive mess meals, coordinate group orders, manage food spending, and engage with their hostel community.

Built as a functional prototype for the **Swiggy Food for Thought 2.0 Challenge**.

---

## The Problem

Hostel students frequently face a familiar set of challenges:

- Repetitive mess menus that may not match individual preferences.
- Expensive delivery when students order independently.
- Difficulty coordinating food orders with friends.
- Limited visibility into monthly food spending.
- Few engaging ways to share feedback and participate in campus food decisions.

MessMate brings these experiences together in one platform.

## Our Solution

MessMate provides five connected modules:

### 1. AI Mess-Gap Radar

- Displays the weekly hostel mess menu.
- Lets students share meal feedback and skip signals.
- Identifies potential gaps between mess meals and student preferences.
- Suggests alternative food options based on configured catalogue data.

**Prototype implementation:** Recommendations currently use a deterministic, rule-based engine. A live AI service is not connected.

### 2. Group Ordering

- Create a group order and invite hostel friends.
- Allow members to maintain individual carts.
- View combined order totals and individual contributions.
- Simulate a consolidated checkout journey.

**Prototype implementation:** Group ordering and checkout are simulated. No live restaurant ordering, payment processing, or delivery dispatch is connected.

### 3. Pocket-Money Mode

- Set a monthly food budget.
- Track recorded food spending.
- View remaining budget and spending history.
- Explore weekly and monthly spending insights.

### 4. Mess-Skip Signal

- Submit feedback when planning to skip a mess meal.
- Retain feedback for the Radar experience.
- Use aggregated signals to inform potential campus food-demand insights.

### 5. Mess Wars

- Explore hostel leaderboards.
- Earn prototype points through eligible group-order journeys.
- View achievements and challenges.
- Encourage friendly participation across the hostel community.

Rewards and points are prototype mechanics, not redeemable benefits.

---

## Technology Stack

| Layer | Technologies |
|---|---|
| Frontend | React, JavaScript, Vite |
| Styling | Tailwind CSS, custom CSS |
| Navigation | React Router |
| API communication | Axios |
| Visualizations | Recharts |
| Icons | Lucide |
| Backend | Java 21, Spring Boot |
| Database | PostgreSQL |
| Database migrations | Flyway |
| Authentication | Spring Security, JWT, BCrypt |
| Containerization | Docker, Docker Compose |
| Testing | Node.js test runner, JUnit, Spring Boot tests |

### Architecture

MessMate uses a modular monolith architecture.

- React frontend communicates with the Spring Boot REST API.
- Spring Boot manages application logic, authentication, and persistence.
- PostgreSQL stores student profiles, campus data, menus, feedback, group orders, budgets, and prototype engagement data.
- Flyway manages database schema migrations.
- Docker Compose runs the backend and PostgreSQL services.

The frontend currently runs separately through Vite during local development.

---

## Getting Started

### Prerequisites

Install:

- Node.js and npm
- Java 21
- Apache Maven
- Docker Desktop with Linux containers enabled
- Git

### 1. Clone the repository

```bash
git clone https://github.com/SamriddhiDua/MessMate.git
cd MessMate
```

### 2. Configure environment variables

Create a local `.env` file in the project root using `.env.example` as a reference.

Configure the required database settings and generate a strong, random JWT signing secret.

Do not commit `.env` or expose credentials.

### 3. Start the backend and database

From the project root:

```bash
docker compose -p messmate up -d --build
```

Check the services:

```bash
docker compose -p messmate ps
```

Backend health:

```text
http://localhost:8081/actuator/health
```

Readiness:

```text
http://localhost:8081/actuator/health/readiness
```

### 4. Start the frontend

Open another terminal:

```bash
cd frontend
npm install
npm run dev -- --host 0.0.0.0 --port 5174
```

Open:

**http://localhost:5174**

### 5. Stop the services

```bash
docker compose -p messmate down
```

This command preserves database volumes. Do not use `-v` unless you intentionally want to delete persistent database data.

---

## Testing and Verification

### Frontend

From the `frontend` directory:

```bash
npm test
npm run lint
npm run build
```

Latest recorded frontend verification:

- 14 automated tests passed.
- ESLint passed.
- Vite production build passed.

### Backend

From the project root:

```bash
mvn -f backend/pom.xml clean verify
```

The backend has been verified with Maven, and the Docker deployment has successfully started against PostgreSQL.

### Database migrations

Flyway manages database schema changes, including:

- Authentication and student profiles.
- Menu management and student menu uploads.
- Hostel configuration.
- Prototype student journeys.
- Recurring weekly menu support.

---

## Prototype Scope and Transparency

MessMate is a functional prototype intended to demonstrate its core user journeys and feasibility.

| Capability | Current status |
|---|---|
| Student registration and login | Implemented |
| Campus and hostel profiles | Implemented |
| Weekly mess menu | Implemented |
| Menu uploads and management | Implemented |
| Mess feedback and skip signals | Implemented |
| Rule-based meal recommendations | Implemented |
| Group creation and cart journeys | Implemented |
| Simulated group checkout | Implemented |
| Budget tracking and insights | Implemented |
| Hostel leaderboard and achievements | Implemented |
| Live AI integration | Not connected |
| Live restaurant ordering | Not connected |
| Live payment processing | Not connected |
| Live delivery or rider dispatch | Not connected |
| Swiggy MCP integration | Not connected |

Swiggy-related integrations are potential future extensions. This prototype does not claim a live Swiggy partnership, API connection, or MCP integration.

Restaurant catalogue and checkout experiences should be treated as simulated unless explicitly identified as verified live functionality.

---

## Future Roadmap

1. **Campus Pilot:** Validate the experience with students and gather real feedback.
2. **Smarter Recommendations:** Explore AI-assisted food recommendations using student preferences and menu data.
3. **Restaurant Integration:** Investigate supported restaurant discovery and ordering integrations.
4. **Group Delivery Efficiency:** Explore consolidated ordering and delivery coordination.
5. **Multi-Campus Expansion:** Support reusable campus, hostel, menu, and restaurant configurations.
6. **Demand Insights:** Develop privacy-conscious aggregate insights to help campus food ecosystems understand student preferences.

---

## Project Structure

```text
MessMate/
├── backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/messmate/
│   │   │   │   ├── campus/
│   │   │   │   ├── config/
│   │   │   │   ├── menu/
│   │   │   │   └── prototype/
│   │   │   └── resources/
│   │   │       └── db/migration/
│   │   └── test/
│   ├── Dockerfile
│   └── pom.xml
├── frontend/
│   ├── src/
│   ├── tests/
│   └── package.json
├── docker-compose.yml
├── .env.example
├── API_DOCUMENTATION.md
├── DEVELOPMENT_GUIDELINES.md
├── PROJECT_PLAN.md
└── README.md
```

---

## Team

**The Mess Fixers**

MessMate is developed as a student-led innovation project for the Swiggy Food for Thought 2.0 Challenge.

**Repository:**  
https://github.com/SamriddhiDua/MessMate

---

*MessMate — Better food decisions. Smarter group orders. Happier hostel life.*
