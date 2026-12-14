# Volt³

Trip planning for battery electric cars. Enter start, destination and how full your battery is; Volt³ works out where to charge, for how long, and what you arrive with.

![Landing page](docs/screenshots/landing.webp)

## What it does

- **Charging plan in the backend.** Real stations from OpenChargeMap along the route, chosen so you never drop below your reserve (default 15 %). Every stop shows power, charging time, battery on arrival and departure, and estimated cost.
- **Energy model that knows about the road.** Consumption is adjusted for elevation (from the route) and outside temperature (from Open-Meteo at the departure time).
- **Charging curve.** Fast chargers slow down as the battery fills; the planner integrates power over a per-car curve instead of assuming a constant rate.
- **Two strategies side by side:** fewest stops, or earliest arrival.
- **Trips:** save, reopen with today's chargers and weather, share as a read-only link, export as GPX.
- **Garage:** several cars, one active, range from battery size and consumption.
- **Account, support tickets, light and dark theme.** The app is in English and prepared for more languages (Transloco).

| Planner | Trips |
|---|---|
| ![Planner](docs/screenshots/planner.webp) | ![Trips](docs/screenshots/trips.webp) |
| **Shared trip** | **Planner, dark theme** |
| ![Shared trip](docs/screenshots/shared-trip.webp) | ![Planner in dark theme](docs/screenshots/planner-dark.webp) |

<p>
  <img src="docs/screenshots/mobile-landing.webp" width="200" alt="Landing page on a phone" />
  <img src="docs/screenshots/mobile-planner.webp" width="200" alt="Planner on a phone" />
  <img src="docs/screenshots/mobile-shared-trip.webp" width="200" alt="Shared trip on a phone" />
  <img src="docs/screenshots/mobile-trips-dark.webp" width="200" alt="Trips on a phone, dark theme" />
</p>

The landing page tells one real plan from Linz to Venice. Scrolling drives the car along the actual elevation profile while the battery drops on the climbs and refills at the two stops.

![The drive section of the landing page](docs/screenshots/landing-drive.webp)

## Architecture

```mermaid
flowchart LR
  subgraph Browser
    A[Angular SPA]
  end
  subgraph "Docker Compose"
    N[nginx<br/>static files + /api proxy]
    Q[Quarkus API]
    DB[(PostgreSQL)]
  end
  A -- "HTTPS, JSON + JWT" --> N
  N -- "/api, /q" --> Q
  Q --> DB
  Q --> ORS[OpenRouteService<br/>routing, elevation, geocoding]
  Q --> OCM[OpenChargeMap<br/>stations]
  Q --> OTM[OpenTripMap<br/>places near stops]
  Q --> OM[Open-Meteo<br/>temperature]
  Q --> SMTP[SMTP<br/>support mails]
```

All external APIs are called by the backend only. The browser never sees an API key; it talks to one origin, and nginx sets a Content Security Policy that only allows that origin for scripts, data and media.

| Layer | Stack |
|---|---|
| Frontend | Angular 22 (standalone, zoneless, signals), Transloco, Leaflet, Lucide icons, own SCSS design tokens |
| Backend | Quarkus 3.40, Java 21, Hibernate ORM with Panache, Flyway, SmallRye JWT, REST Client, Mailer |
| Database | PostgreSQL 17 |
| Delivery | Docker Compose: `db`, `backend`, `frontend` (nginx) |

More detail:
- [docs/CONCEPT.md](docs/CONCEPT.md): features, planner pipeline, energy and charging models, data model, REST API.
- [docs/DESIGN.md](docs/DESIGN.md): the design system (live at `/styleguide`).
- [docs/DECISIONS.md](docs/DECISIONS.md): every decision and its reason.

## Running it

Requirements: Docker with Compose, `openssl` for the key script.

1. Create your environment file and fill it in:
   ```bash
   cp .env.example .env
   ```
   You need free keys from [OpenRouteService](https://openrouteservice.org/dev/#/signup), [OpenChargeMap](https://openchargemap.org/site/profile/applications) and [OpenTripMap](https://dev.opentripmap.org/product), plus SMTP details for the support mails.
2. Generate the JWT key pair and paste the two lines into `.env`:
   ```bash
   ./scripts/gen-jwt-keys.sh
   ```
3. Start everything:
   ```bash
   docker compose up --build
   ```

| What | Where |
|---|---|
| App | http://localhost:8000 |
| API docs (Swagger UI) | http://localhost:8000/q/swagger-ui |
| OpenAPI document | http://localhost:8000/q/openapi |
| Style guide | http://localhost:8000/styleguide |

`.env` is git-ignored. No key, password or token is in the code or in the history.

### Development without Docker

```bash
cd backend && ./mvnw quarkus:dev
```
Quarkus Dev Services starts a PostgreSQL container on its own; the dev UI is at http://localhost:8080/q/dev-ui.

```bash
cd frontend && npm ci && npm start
```
The Angular dev server proxies `/api` and `/q` to port 8080.

## Testing

**Backend (40 tests, `./mvnw test`).**
- *Planner core, pure Java:* energy model, charging curve, stop selection, station selection along the corridor, polyline decoding and elevation filtering. These run on synthetic routes (a straight road with known length, climb and temperature), so every expected value can be worked out by hand.
- *REST API, `@QuarkusTest` against a real PostgreSQL from Dev Services:* register and login, vehicles, places, planning and saving trips, sharing, support tickets. The external API clients are replaced with `@InjectMock`, and sent mail is checked with Quarkus' `MockMailbox`, so the tests never call a real service.

**Frontend.** No unit tests yet. Quality checks are ESLint (`npm run lint`), Prettier (`npm run format:check`) and the production build with style budgets. This is the biggest gap and the first thing to add.

**End to end and accessibility, done by hand in this release:**
- every page on desktop (1440 × 900) and phone (390 × 844), light and dark, with no console errors;
- axe-core (WCAG 2.1 A/AA and best practice) on every page and theme, and on the landing page at six scroll positions: no violations;
- keyboard order and visible focus checked on the landing page and in the app;
- the landing page with the scroll-craft harness: no dead scroll, both clips advance, every text clears 4.5:1 contrast at its worst frame, also with reduced motion;
- Lighthouse on the production build: accessibility, best practices and SEO at 100 for the landing page and login.

A test with a real screen reader is still open.

## Project layout

```
backend/     Quarkus API (at.volt3.*), Flyway migrations, tests
frontend/    Angular app, nginx config, landing assets in public/landing
docs/        concept, design system, decisions, screenshots
scripts/     helper scripts (JWT keys)
scrollcraft/ brief, plan and prompts behind the landing page
```

## Background

Volt³ started as a team project in class 3BHITM at HTL Leonding in the school year 2025/26, built together with **Tamás Liptak** and **Bernhard Focke**: a PHP and MariaDB route planner with Leaflet, charging stations from OpenChargeMap and a trip log.

This repository is a rewrite from scratch. It keeps the idea (plan a trip in an electric car, see where to charge, keep a history) and the green of the original site, and replaces the rest: a new backend, a charging planner that actually plans, a new design system and a new landing page. What changed and why is in [docs/CONCEPT.md](docs/CONCEPT.md#1-what-the-legacy-version-was).

The photographs and clips on the landing page are AI-generated and show no real places.

## License

[MIT](LICENSE)
