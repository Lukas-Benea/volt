# Volt³: Concept

Status: approved in Phase 1, updated after Phase 3 to match the implementation.
Scope: what we build, how the data looks, which endpoints exist, which pages exist.
Small decisions and their reasons live in [DECISIONS.md](DECISIONS.md).

---

## 1. What the legacy version was

Read from `legacy/` (PHP 8, MariaDB, Leaflet, XAMPP, 95 commits, three authors).

| Area | What existed | What was wrong with it |
|---|---|---|
| Routing | ORS directions via `proxy.php`, waypoints, "avoid motorways" | Proxy took raw query params, no validation, keys hard-coded |
| Stations | OCM queried at 5 sample points + destination, 10 km radius, 10 results each | Long routes had gaps of hundreds of km with no stations at all |
| "Smart charging" | `computeRecommendedStops()` in the browser: every 90 % of range, pick the station closest to that km mark | No reserve, no charging time, no power, no connector check, no arrival SoC, no failure case. Promised in the README, never really built |
| POIs | OTM radius search around the destination only | Not linked to charging stops |
| Trips | Log, list, delete, total km / CO₂ | `start_label` empty for most rows, `duration` 0, CO₂ factor undocumented |
| Vehicles | Make, model, year, kWh, kWh/100 km, battery level, active/default flags | Two competing tables (`vehicles`, `user_vehicles`), two flags meaning the same thing |
| Account | Username / password change, 3 preferences | Session auth, DB connection copied into every file |
| Support | Form, row in DB, two mails via PHPMailer | `ticket_id` always NULL, SMTP password in the code |
| Frontend | 1350-line `leaflet.js`, three CSS files with three looks, emoji icons, social-media footer with nine dead links | |

**Kept:** the idea. Plan a trip in an EV, see where to charge, see what is nearby while charging, keep a history.
**Dropped:** everything else.

> Security note found during analysis: the ORS, OCM and OTM keys and the Gmail app password are in the legacy git history (commits `22a9cb7`, `439c833`, `0553a26` and later). Moving them into `.env` hides them from the new repo, but they stay readable in the old one. See DECISIONS D-002.

---

## 2. Product in one paragraph

Volt³ plans long trips for battery electric cars. You enter start, destination and your car's current charge. Volt³ calculates the route, works out how much energy each part of it costs (distance, climbing, outside temperature), and picks real charging stations along the way so you never drop below your reserve. For every stop it tells you how long to charge, what you arrive with and what it will roughly cost. Two plans are shown side by side: fewest stops, or earliest arrival. Plans can be saved, shared as a link and exported as GPX.

Target user: someone who owns or rents an EV and has a trip longer than one battery.

---

## 3. Features

### 3.1 Core (from the brief)

| # | Feature | Page |
|---|---|---|
| F1 | Landing page that tells the story while scrolling, built with the scroll-craft method (brief interview first, layered photographic hero, one peak, own mobile composition, reduced motion), one CTA | `/` |
| F2 | Register, log in, JWT, guarded routes, field-level errors | `/login`, `/register` |
| F3 | Route with start, destination, up to 5 waypoints, autocomplete through backend geocoding | `/plan` |
| F4 | **Charging plan** in the backend: stations along a corridor, stops with power, charge time, SoC on arrival and departure, configurable reserve (default 15 %) | `/plan` |
| F5 | Filters: connector type, minimum power | `/plan` |
| F6 | Places to see near each charging stop | `/plan` |
| F7 | Summary: distance, drive time, charge time, arrival time, CO₂ saved vs. a petrol car | `/plan` |
| F8 | Save trip, list trips, totals (km, CO₂, stops), reopen in planner, delete | `/trips` |
| F9 | Saved places (Home, Work, custom) and recent searches | `/trips`, `/plan` |
| F10 | Garage: vehicle CRUD, exactly one active, live range, model suggestions from seed data | `/garage` |
| F11 | Profile: name, email, password, settings (units, avoid motorways, theme, default reserve) | `/profile` |
| F12 | Support ticket `VOLT-0001`, stored, two mails | `/support` |
| F13 | Loading, empty and error states everywhere, toasts, 404 | all |

### 3.2 Proposed extensions (please confirm)

I picked four that reinforce the charging plan instead of sitting next to it. Each one changes what the plan says, not just what the page shows.

**E1. Realistic energy model: temperature and elevation** (recommended, high value)
The legacy app assumed a flat road at 20 °C. Real consumption on an Alpine trip in January can be 30 to 40 % higher, which is exactly when a plan that ignores it strands you.
- ORS already returns elevation for every route point (`elevation=true`), so climbing and descent cost nothing extra to fetch.
- Temperature at departure comes from Open-Meteo (free, no key, called by the backend only).
- Visible result: an **elevation profile** under the map with charging stops marked on it, and a line in the summary like "Cold weather adds about 18 % to consumption".
- Formula is documented in code and in DECISIONS.

**E2. Two charging strategies side by side** (recommended, high value)
This replaces the vague "fastest vs. fewest stops route" idea with the trade-off EV drivers actually face: charging to 80 % is fast, charging to 95 % is slow. Same road, two plans:
- *Fewest stops:* charge higher, stop less often.
- *Earliest arrival:* short stops at high-power chargers in the fast part of the charging curve.
Shown as two tabs with total time, stops and cost, so you pick before saving. No second routing call needed.

**E3. Charging cost estimate** (recommended, cheap)
Price per kWh for AC, DC and home charging in the profile (sensible defaults, user can change them). Cost per stop and per trip, plus "cost per 100 km". No made-up live prices: OCM's price field is mostly empty or free text, so we only show it as a hint when present.

**E4. Share link and GPX export** (recommended, cheap)
- "Share" creates a read-only link `/s/<token>` that works without an account; it can be revoked.
- "Export" downloads a GPX file with route and charging stops for a car or phone navigation app.

**Not proposed now** (can come later):
- *Preferred charging networks:* useful, but OCM operator data is patchy in some regions; I would rather not ship something that silently does nothing.
- *Dashboard with charts:* the trips page gets totals and a small monthly bar chart, no separate dashboard page.
- *Plug-in hybrids:* the charging plan is meaningless when an engine takes over. Volt³ focuses on battery electric cars. (Changes the old "E- und Hybridautos" wording; see DECISIONS D-005.)

---

## 4. Charging planner (F4 + E1 + E2)

Lives in `backend/.../planning/`, pure Java, no Quarkus or HTTP inside, so it is unit-testable.

### 4.1 Pipeline

```
PlanRequest
  -> RoutingClient (ORS)          route geometry, distance, duration, elevation per point
  -> RouteProfile                 cumulative km, segment energy (kWh) per segment
  -> WeatherClient (Open-Meteo)   temperature at start and at the midpoint
  -> StationClient (OCM)          stations inside a corridor along the polyline
  -> StationFilter                connectors, min power, operational status, dedupe
  -> StationProjector             km position along route + detour distance per station
  -> ChargingPlanner              stops for each strategy
  -> PlanSummary                  totals, cost, CO2, arrival time
```

### 4.2 Energy model

```
segmentKWh = distanceKm * baseConsumption/100 * tempFactor
           + max(0, climbM)   * massKg * g / (3.6e6 * driveEfficiency)
           - max(0, descentM) * massKg * g / 3.6e6 * regenEfficiency
```
- `tempFactor` grows below about 15 °C and slightly above about 28 °C (exact curve and source in DECISIONS once implemented).
- Usable battery, not gross, is the 100 % reference.

### 4.3 Charging time model

Charging power is not constant. We integrate in 1 % SoC steps:
```
powerAt(soc) = min(stationKw, carMaxDcKw) * curve(soc)
curve: 1.0 up to 50 %, 0.8 to 70 %, 0.55 to 80 %, 0.3 to 100 %
```
AC charging uses `min(stationKw, carMaxAcKw)` flat. The curve is a generic approximation, documented as such.

### 4.4 Stop selection

Stations sorted by route position become nodes in a directed acyclic graph: `start -> stations -> destination`. An edge exists when the leg is drivable without falling below the reserve. Edge cost depends on the strategy:

- *Fewest stops:* minimise (number of stops, total time), departure SoC up to the user's charge target (default 80 %, max 95 % for this strategy).
- *Earliest arrival:* minimise total time = drive + detour + charge; at each stop charge only what the next leg needs plus the reserve, capped at 80 %.

Shortest path over a DAG is O(n²) for n stations, fine for the few hundred stations a corridor returns. Unlike the legacy greedy pick, this never chooses a station that leads into a dead end.

### 4.5 Outcomes

| Case | Result |
|---|---|
| Destination reachable with start SoC | `NO_CHARGING_NEEDED`, zero stops |
| Plan found | `OK`, list of stops |
| A gap larger than the car's range exists | `UNREACHABLE`, with the km where the gap starts and the nearest station before it, so the UI can explain |
| Start SoC already below reserve | Normal status plus `startBelowReserve: true`; the first leg may go down to 3 % to reach a station |

### 4.6 Unit tests (minimum)

- reachable without charging, including exactly on the reserve boundary
- no station in range
- one stop, several stops, last leg short
- reserve respected on every leg
- filter removes all stations
- strategies differ on a long trip (fewest stops has fewer stops, earliest arrival is not slower)
- climbing increases energy, descent recovers part of it, cold increases it
- charging time is monotonic and slows above 80 %

### 4.7 CO₂ comparison

```
co2SavedKg = distanceKm * (petrolGPerKm - evKWhPerKm * gridGPerKWh) / 1000
```
Constants (petrol car g/km, grid intensity g/kWh) live in one config class with a source comment. Grid intensity defaults to Austria and is shown in the UI tooltip so the number is explainable. Values are researched and cited in Phase 3, not invented here.

---

## 5. Data model

PostgreSQL. IDs are `uuid` for user-facing resources (no guessable `/trips/27`), `bigint` for catalog rows. All timestamps `timestamptz`.

```mermaid
erDiagram
    APP_USER ||--|| USER_SETTINGS : has
    APP_USER ||--o{ VEHICLE : owns
    APP_USER ||--o{ TRIP : plans
    APP_USER ||--o{ SAVED_PLACE : keeps
    APP_USER ||--o{ RECENT_SEARCH : searched
    APP_USER |o--o{ SUPPORT_TICKET : opens
    VEHICLE_MODEL |o--o{ VEHICLE : "based on"
    VEHICLE |o--o{ TRIP : "used for"
    TRIP ||--o{ TRIP_WAYPOINT : via
    TRIP ||--o{ TRIP_CHARGING_STOP : stops

    APP_USER {
        uuid id PK
        citext email UK
        varchar display_name
        varchar password_hash "bcrypt"
        timestamptz created_at
        timestamptz updated_at
    }
    USER_SETTINGS {
        uuid user_id PK,FK
        varchar unit_system "KM | MI"
        boolean avoid_highways
        varchar theme "SYSTEM | LIGHT | DARK"
        smallint default_reserve_pct "default 15"
        smallint default_charge_target_pct "default 80"
        numeric price_home_kwh
        numeric price_ac_kwh
        numeric price_dc_kwh
        char currency "EUR"
        varchar locale "en"
    }
    VEHICLE_MODEL {
        bigint id PK
        varchar make
        varchar model
        varchar variant
        smallint year_from
        numeric usable_battery_kwh
        numeric consumption_kwh_100km
        numeric max_dc_kw
        numeric max_ac_kw
        varchar_array connectors
        integer mass_kg
    }
    VEHICLE {
        uuid id PK
        uuid user_id FK
        bigint model_id FK "nullable"
        varchar nickname
        varchar make
        varchar model
        numeric usable_battery_kwh
        numeric consumption_kwh_100km
        numeric max_dc_kw
        numeric max_ac_kw
        varchar_array connectors
        integer mass_kg
        smallint last_soc_pct
        boolean active "partial unique index per user"
        timestamptz created_at
    }
    TRIP {
        uuid id PK
        uuid user_id FK
        uuid vehicle_id FK "nullable, set null"
        varchar vehicle_label "kept if the car is deleted"
        varchar title
        varchar origin_label
        double origin_lat
        double origin_lon
        varchar destination_label
        double destination_lat
        double destination_lon
        varchar strategy "FEWEST_STOPS | EARLIEST_ARRIVAL"
        smallint start_soc_pct
        smallint reserve_pct
        smallint arrival_soc_pct
        integer distance_m
        integer drive_s
        integer charge_s
        numeric energy_kwh
        numeric cost_estimate
        char currency
        integer co2_saved_g
        numeric temperature_c
        text geometry "encoded polyline"
        jsonb elevation_profile
        varchar share_token UK "nullable"
        timestamptz departure_at
        timestamptz created_at
    }
    TRIP_WAYPOINT {
        bigint id PK
        uuid trip_id FK
        smallint position
        varchar label
        double lat
        double lon
    }
    TRIP_CHARGING_STOP {
        bigint id PK
        uuid trip_id FK
        smallint position
        bigint ocm_id
        varchar name
        varchar operator
        double lat
        double lon
        numeric power_kw
        varchar connector
        double route_km
        smallint arrive_soc_pct
        smallint depart_soc_pct
        integer charge_s
        numeric cost_estimate
    }
    SAVED_PLACE {
        uuid id PK
        uuid user_id FK
        varchar kind "HOME | WORK | CUSTOM"
        varchar label
        varchar address
        double lat
        double lon
    }
    RECENT_SEARCH {
        uuid id PK
        uuid user_id FK
        varchar label
        double lat
        double lon
        timestamptz searched_at
    }
    SUPPORT_TICKET {
        bigint id PK
        integer number UK "sequence, shown as VOLT-0001"
        uuid user_id FK "nullable"
        varchar name
        citext email
        varchar category "PLANNING | ACCOUNT | BUG | OTHER"
        varchar subject
        text message
        varchar status "OPEN | CLOSED"
        timestamptz created_at
    }
```

Notes
- Trips store a **snapshot** of the plan (stops, geometry, elevation). Stations change; a saved trip must still show what was planned.
- HOME and WORK are unique per user (partial unique index); CUSTOM is unlimited.
- `RECENT_SEARCH` keeps the last 10 per user, deduplicated by label.
- Vehicles copy the model values instead of only referencing them, so a user can correct a value for their own car.

### Flyway migrations (planned)

| Version | Content |
|---|---|
| V1 | `citext` extension, users, settings |
| V2 | vehicle_model, vehicle |
| V3 | trip, trip_waypoint, trip_charging_stop |
| V4 | saved_place, recent_search |
| V5 | support_ticket, ticket number sequence |
| V6 | seed: about 15 common EV models in Europe (values from manufacturer data, sources in the migration comment) |

---

## 6. REST API

Base path `/api/v1`. JSON. Auth with `Authorization: Bearer <jwt>` unless marked public. OpenAPI at `/q/openapi`, Swagger UI at `/q/swagger-ui`.

Error format for every 4xx/5xx (exception mapper):
```json
{ "status": 400, "code": "VALIDATION_FAILED", "message": "Some fields are invalid.",
  "fields": [{ "field": "email", "code": "EMAIL_TAKEN", "message": "This email is already registered." }],
}
```
`code` values are stable keys the frontend translates; `message` is an English fallback.

### Auth and account
| Method | Path | Auth | Purpose |
|---|---|---|---|
| POST | `/auth/register` | public | create account, returns token + user |
| POST | `/auth/login` | public | returns token + user |
| GET | `/me` | user | current user incl. settings |
| PATCH | `/me` | user | display name, email |
| PUT | `/me/password` | user | current + new password |
| GET / PUT | `/me/settings` | user | units, highways, theme, reserve, charge target, prices |
| DELETE | `/me` | user | delete account and all data |

### Geocoding (proxy to ORS)
| Method | Path | Auth | Purpose |
|---|---|---|---|
| GET | `/geo/autocomplete?q=&lat=&lon=` | user | suggestions, biased to the user's area, cached |
| GET | `/geo/reverse?lat=&lon=` | user | "use my location" |

### Vehicles
| Method | Path | Purpose |
|---|---|---|
| GET | `/vehicle-models?q=` | catalog search (public) |
| GET | `/vehicles` | list own |
| POST | `/vehicles` | create (first one becomes active) |
| PUT | `/vehicles/{id}` | update |
| DELETE | `/vehicles/{id}` | delete (another one becomes active if needed) |
| POST | `/vehicles/{id}/activate` | make active |

### Planning
| Method | Path | Purpose |
|---|---|---|
| POST | `/plans` | stateless: route + charging plans for both strategies |
| GET | `/pois?lat=&lon=&radius=` | places near a point (proxy to OTM), cached |

`POST /plans` request (short):
```json
{ "origin": {"label":"Linz","lat":48.30,"lon":14.29},
  "destination": {"label":"Venice","lat":45.44,"lon":12.32},
  "waypoints": [], "vehicleId": "…", "startSocPct": 85, "reservePct": 15,
  "chargeTargetPct": 80, "departureAt": "2026-11-20T08:00:00+01:00",
  "avoidHighways": false, "filters": {"connectors":["CCS2"], "minPowerKw": 50} }
```
Response: `route` (geometry, distance, duration, elevation profile), `weather`, `plans[]` (one per strategy: status, stops, summary), `warnings[]`.

### Trips
| Method | Path | Purpose |
|---|---|---|
| GET | `/trips?page=&size=` | list, newest first |
| GET | `/trips/stats` | totals + per month |
| GET | `/trips/{id}` | full snapshot |
| POST | `/trips` | save a plan: body is the plan request plus the chosen strategy; the server plans again (cached) instead of trusting numbers from the browser |
| PATCH | `/trips/{id}` | rename |
| DELETE | `/trips/{id}` | delete |
| POST | `/trips/{id}/share` | create share token |
| DELETE | `/trips/{id}/share` | revoke |
| GET | `/trips/{id}/export.gpx` | GPX download |
| GET | `/shared/{token}` | public read-only snapshot |

### Places
| Method | Path | Purpose |
|---|---|---|
| GET / POST | `/places` | list / create |
| PUT / DELETE | `/places/{id}` | update / delete |
| GET / DELETE | `/recent-searches` | list / clear (entries are written by `/geo` selection, `POST /recent-searches`) |

### Support
| Method | Path | Purpose |
|---|---|---|
| POST | `/support/tickets` | public or logged in, returns `VOLT-0007` |
| GET | `/support/tickets` | own tickets |

Rate limits: login and support are limited per IP (simple in-memory bucket), external proxies are cached (Caffeine) to stay inside free API quotas.

---

## 7. Pages and navigation

```mermaid
flowchart LR
    L["/ Landing"] -->|Plan a route| R["/register"]
    L --> LI["/login"]
    R --> P
    LI --> P["/plan"]
    subgraph App ["App shell (logged in)"]
      P <--> T["/trips"]
      P <--> G["/garage"]
      T -->|reopen| P
      PR["/profile"]
      S["/support"]
    end
    SH["/s/:token shared trip (public)"]
    SG["/styleguide (dev)"]
    NF["** 404"]
```

App shell
- Desktop: slim left rail with Plan, Trips, Garage; account menu (Profile, Support, Log out) at the bottom.
- Mobile: bottom tab bar with the same three, account via avatar in the top bar. The planner hides the tab bar behind the sheet when it is fully expanded.

| Route | Lazy chunk | Guard | Key states |
|---|---|---|---|
| `/` | landing | guest-friendly | reduced-motion variant |
| `/login`, `/register` | auth | redirect if logged in | field errors, submitting |
| `/plan`, `/plan?trip=:id` | planner | auth | no vehicle yet, planning, unreachable, API down |
| `/trips` | trips | auth | empty, loading skeleton |
| `/garage` | garage | auth | empty (first car onboarding) |
| `/profile` | profile | auth | saved toast, wrong password |
| `/support` | support | none | sent state with ticket number |
| `/s/:token` | shared | none | revoked / not found |
| `/styleguide` | styleguide | dev only | |
| `**` | not-found | none | |

Planner layout
- Desktop: 400 px side panel (form, strategy tabs, stop list, summary) and map; elevation profile docks under the map.
- Mobile: full-screen map, bottom sheet with three snap points (peek: summary line, half: stops, full: form). Draggable, also keyboard and screen-reader operable (buttons for each snap point).

---

## 8. Architecture

```mermaid
flowchart LR
  subgraph Browser
    A[Angular SPA]
  end
  subgraph Server
    Q[Quarkus API]
    DB[(PostgreSQL)]
  end
  A -- "JSON + JWT" --> Q
  Q --> DB
  Q --> ORS[OpenRouteService]
  Q --> OCM[OpenChargeMap]
  Q --> OTM[OpenTripMap]
  Q --> OM[Open-Meteo]
  Q --> SMTP[SMTP]
```

Backend packages
```
at.volt3
  auth/        AuthResource, AuthService, PasswordHasher, TokenService
  user/        MeResource, UserService, User, UserSettings
  vehicle/     VehicleResource, VehicleModelResource, VehicleService, entities, DTOs
  planning/    PlanResource, PlanService, ChargingPlanner, EnergyModel, ChargingCurve, RouteProfile, StationProjector
  trip/        TripResource, SharedTripResource, TripService, GpxWriter, entities
  place/       PlaceResource, RecentSearchResource
  geo/         GeoResource, PoiResource
  support/     SupportResource, SupportService, mail templates
  integration/ ors/, ocm/, otm/, openmeteo/  (REST clients + mappers)
  common/      error/ (ApiError, mappers), config/, validation/
```

Frontend
```
src/app
  core/        auth (service, guard, interceptor), api (typed clients), i18n, theme, toast
  shared/      ui/ (button, input, card, sheet, toast, badge, icon, skeleton...), pipes, directives
  features/
    landing/  auth/  planner/  trips/  garage/  profile/  support/  shared-trip/  styleguide/  not-found/
  features/planner/
    map/       map.component, route-layer, station-layer, poi-layer, map.service
    form/      place-input (autocomplete), vehicle-picker, filters
    plan/      strategy-tabs, stop-list, stop-card, summary, elevation-chart
    planner.store.ts  (signals)
```

---

## 9. External APIs and limits

| API | Used for | Free limit (approx., check in Phase 3) | Mitigation |
|---|---|---|---|
| OpenRouteService | directions + elevation, geocode autocomplete | daily quotas per endpoint | debounce 250 ms, min 3 chars, cache 24 h |
| OpenChargeMap | stations along polyline (`polyline` + `distance` params) | fair use | split long routes into chunks, cache 1 h |
| OpenTripMap | places near stops | daily quota | only on demand when a stop is opened, cache 24 h |
| Open-Meteo | temperature at departure | no key, fair use | cache 1 h per rounded coordinate |

If an API fails, the plan still returns what it can and lists a `warning` (for example "Places are unavailable right now"), instead of failing the whole request.

---

## 10. Out of scope (for now)

Live charger availability, payment, turn-by-turn navigation, native apps, admin backend for support tickets, German translation (prepared, not written), plug-in hybrids.
