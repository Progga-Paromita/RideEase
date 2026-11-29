# RideEase — Local Ride-Booking Web Application

RideEase is a clean, full-stack ride-booking web application built for everyday travel around Khulna. Passengers can check upfront distance and fare estimates between landmarks (such as KUET Main Gate, Fulbarigate, Shibbari More, Sonadanga, Dakbangla, and Rupsha Ghat), book Bike or Car rides, save favorite places, track live trip progress, pay with cash, rate drivers, and contact support. Drivers apply with their license and vehicle details, go online once approved, accept or decline ride requests, complete trips, and track their earnings and reviews. Administrators oversee users, driver approvals, fare/commission pricing, known places, support messages, and live platform metrics.

> **Role Mapping Note:** RideEase maps the standard lab user types `BUYER`, `SELLER`, and `ADMIN` to **`PASSENGER` (`ROLE_PASSENGER`)**, **`DRIVER` (`ROLE_DRIVER`)**, and **`ADMIN` (`ROLE_ADMIN`)**.

---

## Demo Accounts

When running outside the `test` profile, `DataSeeder` automatically creates three ready-to-use demo accounts:

| User Type | Email | Password | Notes |
|---|---|---|---|
| **Admin** | `admin@rideease.com` | `Admin@123` | Full dashboard, user, driver, pricing, place, and support access |
| **Passenger** | `passenger@rideease.com` | `Passenger@123` | Ready to book rides, save favorites, pay cash, and leave ratings |
| **Driver** | `driver@rideease.com` | `Driver@123` | Approved & online (`Toyota Corolla Axio`, `KHULNA-GA-11-2045`) |

---

## Architecture Diagram

```mermaid
flowchart TD
    Browser["Passenger / Driver / Admin Browser"]
    ApiClient["HTTP / JSON Clients"]

    subgraph SpringBoot["Spring Boot 3.3.5 Application (com.kuet.rideease)"]
        Sec["Spring Security Filter Chain + DriverApprovalFilter + CSRF"]
        WebCtrl["Thymeleaf Web Controllers (web/*)"]
        RestCtrl["REST Controllers under /api (controller/*)"]
        ExHandler["GlobalExceptionHandler (@RestControllerAdvice)"]
        Proxies["Service Proxies (RideServiceProxy, CachingPlaceServiceProxy)"]
        Services["Core Services (User, Driver, Ride, Place, Pricing, Complaint, Statistics)"]
        Patterns["Design Patterns (Singleton, Factories, Adapters, Bridge, Flyweight)"]
        Repos["Spring Data JPA Repositories"]
    end

    Flyway["Flyway Migrations (V1 Schema, V2 Seed)"]
    DB[("PostgreSQL 16")]
    Actuator["Actuator (/actuator/health, /actuator/prometheus)"]
    Prom["Prometheus + Grafana (Optional Monitoring)"]

    Browser --> Sec
    ApiClient --> Sec
    Sec --> WebCtrl
    Sec --> RestCtrl
    WebCtrl --> Proxies
    WebCtrl --> Services
    RestCtrl --> Proxies
    RestCtrl --> Services
    WebCtrl -.-> ExHandler
    RestCtrl -.-> ExHandler
    Proxies --> Services
    Services --> Patterns
    Services --> Repos
    Repos --> DB
    Flyway --> DB
    Prom --> Actuator
```

---

## Entity-Relationship (ER) Diagram

```mermaid
erDiagram
    USERS ||--o{ USER_ROLES : has
    ROLES ||--o{ USER_ROLES : assigned_to
    USERS ||--o| DRIVER_PROFILES : owns
    DRIVER_PROFILES ||--o{ VEHICLES : registers
    USERS ||--o{ FAVORITE_LOCATIONS : saves
    PLACES ||--o{ FAVORITE_LOCATIONS : referenced_by
    USERS ||--o{ RIDES : books_as_passenger
    USERS ||--o{ RIDES : drives_as_driver
    PLACES ||--o{ RIDES : pickup_or_dropoff
    RIDES ||--o{ RIDE_REJECTIONS : declined_in
    USERS ||--o{ RIDE_REJECTIONS : declines
    RIDES ||--o| PAYMENTS : paid_by
    RIDES ||--o| RATINGS : rated_in
    USERS ||--o{ COMPLAINTS : submits
    RIDES ||--o{ COMPLAINTS : optionally_links
    USERS ||--o{ NOTIFICATIONS : receives

    ROLES {
        bigint id PK
        varchar name UK
    }
    USERS {
        bigint id PK
        varchar name
        varchar email UK
        varchar phone
        varchar password_hash
        varchar preferred_payment
        boolean active
        timestamp created_at
    }
    DRIVER_PROFILES {
        bigint id PK
        bigint user_id FK
        varchar license_number UK
        varchar national_id UK
        varchar approval_status
        varchar rejection_reason
        boolean online
    }
    VEHICLES {
        bigint id PK
        bigint driver_profile_id FK
        varchar model
        varchar plate_number UK
        int seat_count
        varchar vehicle_type
    }
    PLACES {
        bigint id PK
        varchar name UK
        varchar area
        double latitude
        double longitude
        boolean active
    }
    FAVORITE_LOCATIONS {
        bigint id PK
        bigint user_id FK
        bigint place_id FK
        varchar label
    }
    RIDES {
        bigint id PK
        bigint passenger_id FK
        bigint driver_id FK
        bigint pickup_place_id FK
        bigint dropoff_place_id FK
        varchar vehicle_type
        numeric distance_km
        numeric fare
        numeric commission_amount
        numeric driver_earning
        varchar status
        varchar cancel_reason
        bigint version
    }
    PAYMENTS {
        bigint id PK
        bigint ride_id FK
        varchar method
        numeric amount
        varchar status
    }
    RATINGS {
        bigint id PK
        bigint ride_id FK
        bigint passenger_id FK
        bigint driver_id FK
        int stars
        varchar comment
    }
    COMPLAINTS {
        bigint id PK
        bigint user_id FK
        bigint ride_id FK
        varchar subject
        varchar message
        varchar admin_reply
        varchar status
    }
    PRICING_SETTINGS {
        bigint id PK
        numeric base_fare
        numeric bike_per_km
        numeric car_per_km
        numeric commission_percent
    }
    NOTIFICATIONS {
        bigint id PK
        bigint user_id FK
        varchar message
        boolean read_flag
    }
```

---

## Design Patterns Used (`com.kuet.rideease.pattern`)

| # | Pattern | Class(es) | Where & Why It Is Used |
|---|---|---|---|
| 1 | **Singleton** | `PricingSettingsCache` | Thread-safe single in-memory snapshot of base fare, per-km rates, and commission percent; read during fare calculation and refreshed by `PricingService` when an admin saves prices. |
| 2 | **Factory** | `FareCalculatorFactory`, `BikeFareCalculator`, `CarFareCalculator` | Selects the Bike or Car fare calculation strategy in `PricingService` and `RideServiceImpl`. |
| 3 | **Factory** | `PaymentProcessorFactory`, `CashPaymentProcessor` | Instantiates the payment processor for completed rides in `RideServiceImpl.createPayment` (Cash today, extensible to wallets/cards). |
| 4 | **Adapter** | `DistanceServiceAdapter`, `LegacyGeoCalculator` | Adapts `LegacyGeoCalculator` (array-based spherical meter signature) to our `DistanceService` interface returning `BigDecimal` kilometers. |
| 5 | **Adapter** | `SmsGatewayAdapter`, `ExternalSmsClient` | Adapts phone formatting for the simulated third-party `ExternalSmsClient` into our `MessageSender` interface. |
| 6 | **Bridge** | `RideNotification` (`RideAcceptedNotification`, `RideCompletedNotification`, `RideCancelledNotification`) + `NotificationChannel` (`InAppChannel`, `SmsLogChannel`) | Decouples ride lifecycle message types from delivery channels in `RideServiceImpl`, storing in-app alerts in `notifications` and logging SMS dispatches. |
| 7 | **Proxy** | `RideServiceProxy` | `@Primary` proxy wrapping `RideServiceImpl` to verify passenger/driver/admin ownership and write `[AUDIT]` log entries before delegating. |
| 8 | **Proxy** | `CachingPlaceServiceProxy` | `@Primary` proxy wrapping `PlaceServiceImpl` to cache active place lists and individual place lookups, clearing cache on admin writes. |
| 9 | **Flyweight** | `VehicleTypeFlyweightFactory`, `VehicleTypeInfo` | Shares immutable `VehicleTypeInfo` metadata (label, seat count, icon text, description) across fare estimates, driver profiles, and ride views. |

---

## REST API Endpoints (under `/api`)

| Method | Endpoint | Access | Success Status | Purpose |
|---|---|---|---|---|
| `POST` | `/api/passengers` | Public | `201 Created` + `Location` | Register a new passenger account |
| `POST` | `/api/drivers` | Public | `201 Created` + `Location` | Submit a driver application with license & vehicle |
| `GET` | `/api/users` | Admin | `200 OK` | List all user accounts |
| `GET` | `/api/users/{id}` | Self / Admin | `200 OK` | Get user profile details |
| `PUT` | `/api/users/{id}` | Self / Admin | `200 OK` | Update name, phone, and preferred payment |
| `PATCH` | `/api/users/{id}/account-status` | Admin | `200 OK` | Pause or reactivate a user account |
| `DELETE` | `/api/users/{id}` | Admin | `204 No Content` | Delete a user account |
| `GET` | `/api/users/{id}/favorite-locations` | Self / Admin | `200 OK` | List saved favorite places |
| `POST` | `/api/users/{id}/favorite-locations` | Self / Admin | `201 Created` + `Location` | Save a favorite place |
| `DELETE` | `/api/users/{id}/favorite-locations/{favId}` | Self / Admin | `204 No Content` | Remove a favorite place |
| `GET` | `/api/places` | Authenticated | `200 OK` | List active places (or all places for admin) |
| `GET` | `/api/places/{id}` | Authenticated | `200 OK` | Get a single place by ID |
| `POST` | `/api/places` | Admin | `201 Created` + `Location` | Add a new known place |
| `PUT` | `/api/places/{id}` | Admin | `200 OK` | Edit an existing known place |
| `DELETE` | `/api/places/{id}` | Admin | `204 No Content` | Delete an unused place |
| `POST` | `/api/fare-estimates` | Authenticated | `200 OK` | Calculate Haversine distance and estimated fare |
| `GET` | `/api/rides` | Authenticated | `200 OK` | List rides for current passenger, driver, or admin |
| `POST` | `/api/rides` | Passenger | `201 Created` + `Location` | Request a new ride |
| `GET` | `/api/rides/{id}` | Owner / Driver / Admin | `200 OK` | Get ride details |
| `PATCH` | `/api/rides/{id}/status` | Passenger / Driver / Admin | `200 OK` | Transition ride (`ACCEPTED`, `IN_TRANSIT`, `COMPLETED`, `CANCELLED`) |
| `DELETE` | `/api/rides/{id}` | Admin | `204 No Content` | Delete a ride record |
| `POST` | `/api/rides/{id}/rejections` | Driver | `201 Created` + `Location` | Decline an incoming `PENDING` ride |
| `POST` | `/api/rides/{id}/payment` | Passenger / Admin | `201 Created` + `Location` | Record Cash payment for a completed ride |
| `GET` | `/api/rides/{id}/payment` | Owner / Driver / Admin | `200 OK` | Retrieve payment details for a ride |
| `POST` | `/api/rides/{id}/rating` | Passenger | `201 Created` + `Location` | Rate driver (1–5 stars + comment) after completion |
| `GET` | `/api/rides/{id}/rating` | Owner / Driver / Admin | `200 OK` | Retrieve rating for a ride |
| `GET` | `/api/drivers` | Admin | `200 OK` | List all driver profiles and applications |
| `GET` | `/api/drivers/{id}` | Driver Owner / Admin | `200 OK` | Get driver profile details |
| `PATCH` | `/api/drivers/{id}/approval` | Admin | `200 OK` | Approve or reject (with reason) a driver application |
| `PATCH` | `/api/drivers/{id}/availability` | Driver / Admin | `200 OK` | Toggle driver online/offline status |
| `GET` | `/api/drivers/{id}/earnings` | Driver / Admin | `200 OK` | Get completed trips, commission, and net earnings |
| `GET` | `/api/drivers/{id}/ratings` | Authenticated | `200 OK` | List passenger reviews for a driver |
| `GET` | `/api/pricing-settings` | Authenticated | `200 OK` | Get current base fare, per-km rates, and commission |
| `PUT` | `/api/pricing-settings` | Admin | `200 OK` | Update fare and commission settings |
| `GET` | `/api/statistics` | Admin | `200 OK` | Get admin dashboard summary counts and income |
| `GET` | `/api/complaints` | Authenticated | `200 OK` | List own complaints (or all complaints for admin) |
| `POST` | `/api/complaints` | Authenticated | `201 Created` + `Location` | Submit a support message / complaint |
| `GET` | `/api/complaints/{id}` | Owner / Admin | `200 OK` | View a single complaint |
| `PATCH` | `/api/complaints/{id}` | Admin | `200 OK` | Reply to a complaint and/or mark `RESOLVED` |
| `DELETE` | `/api/complaints/{id}` | Owner / Admin | `204 No Content` | Delete a complaint |

---

## How to Run Locally

### 1. Environment Setup
Copy `.env.example` to `.env` and set your local values:
```bash
cp .env.example .env
```

### 2. Option A — Full Docker Compose (Recommended)
Starts PostgreSQL 16 and builds/runs the Spring Boot container:
```bash
docker compose up --build
```
Open **http://localhost:8080** in your browser.

### 3. Option B — Local Java 17 + Maven with Docker PostgreSQL
```bash
docker compose up -d db
mvn spring-boot:run
```
Open **http://localhost:8080**.

### 4. Optional Monitoring Stack (Prometheus + Grafana)
While the app is running on port `8080`:
```bash
docker compose -f docker-compose.monitoring.yml up -d
```
- **Actuator Health**: http://localhost:8080/actuator/health
- **Prometheus Metrics**: http://localhost:8080/actuator/prometheus
- **Prometheus UI**: http://localhost:9090
- **Grafana UI**: http://localhost:3000 (default `admin` / `admin`, preloaded with **RideEase Application Overview** dashboard)

---

## How to Run Tests

Unit tests (`*Test.java` via Maven Surefire) and integration tests (`*IT.java` via Maven Failsafe on H2 in PostgreSQL mode with `test` profile) run together with:

```bash
mvn clean verify
```

---

## CI/CD, Branch Strategy & Deployment Guide

### Branch Strategy & Main Branch Protection
- Day-to-day feature work is committed to `develop` and merged into `main` through Pull Requests.
- **To enable `main` branch protection on GitHub (after pushing your repository):**
  1. Open your GitHub repository and go to **Settings -> Branches -> Add branch ruleset** (or **Add branch protection rule**).
  2. Set **Branch name pattern** to `main`.
  3. Enable **Require a pull request before merging** and check **Require approvals** (at least 1 review).
  4. Enable **Require status checks to pass before merging** and select the `build-and-verify` job from `.github/workflows/ci.yml`.
  5. Enable **Do not allow bypassing the above settings** and save.

### CI/CD Pipeline (`.github/workflows/ci.yml`)
1. On every `push` and `pull_request` to `develop` or `main`, GitHub Actions checks out the repo, configures Temurin JDK 17 with Maven caching, runs `mvn -B clean verify`, and builds the multi-stage Docker image.
2. On `push` to `main` (after `build-and-verify` succeeds), the `deploy-to-render` job triggers Render deployment via `POST` to `RENDER_DEPLOY_HOOK_URL`.

### Render Deployment Steps
1. Push your repository to GitHub (`develop` and `main`).
2. In [Render](https://render.com), create a **PostgreSQL** instance (or use the included `render.yaml` Blueprint) and note its JDBC connection details (`jdbc:postgresql://<host>:5432/<db>`).
3. Create a **Web Service** using the **Docker** runtime pointing to your `main` branch, disable **Auto-Deploy** (so GitHub Actions controls deployment after tests pass), and set environment variables: `PORT=8080`, `DB_URL`, `DB_USER`, `DB_PASSWORD`.
4. Copy the service's **Deploy Hook URL** from Render (**Settings -> Deploy Hook**) and add it in GitHub (**Settings -> Secrets and variables -> Actions**) as `RENDER_DEPLOY_HOOK_URL`.
