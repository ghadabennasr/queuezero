# QueueZero

> **Know before you go.** An Android app that tells you how long you will wait at a public office, before you leave home.

![Kotlin](https://img.shields.io/badge/Android-Kotlin%20%2B%20Compose-3DDC84)
![Spring Boot](https://img.shields.io/badge/Backend-Spring%20Boot%204-6DB33F)
![PostgreSQL](https://img.shields.io/badge/Database-PostgreSQL%2018-336791)
![Data](https://img.shields.io/badge/Data-100%25%20simulated-orange)

```text
+--------------------------------+

Q U E U E Z E R O
Post office - Tunis Centre
waiting now ........ ~ 12 min
people ahead ........ 6
counters open ....... 3

[ SIMULATED DATA - NOT REAL ]
+--------------------------------+
```

---

## The idea

Everyone knows the feeling: you take half a day off, queue at the post office or the municipality, and discover the line is two hours long. QueueZero answers one question: **"If I go now, how long will I wait, and when would be better?"**

QueueZero is **not** an appointment system, **not** a ticket or queue-number system, and **not** connected to any government platform.

## A note on honesty

**Every number in this project is simulated.** The offices are fictional (all named "Demo ..."), and the queues come from a configurable simulator. No real institution is involved, and no data comes from the real world. Accuracy figures measured by this project describe how well a predictor follows the simulator, **not** how it would perform in a real office. The app and the API label the data as simulated everywhere.

## What it does

- **Explore** public service locations, with search by name and filter by category.
- **Live queue**: people waiting, counters open, estimated wait, and when the data was produced.
- **History**: a chart of the last 6 hours, 24 hours, or 7 days.
- **Accounts**: registration and login. People stay logged in for up to 30 days, with encrypted tokens on the phone.
- **Predictions**: busier or quieter than usual, expected waits for the next open hours, and the best and busiest times of each day.
- **Favorites**: saved offices on the home page, each with its current wait.
- **Map**: every office on an OpenStreetMap map (MapLibre and OpenFreeMap, no key needed).
- **Alerts**: a phone notification when the wait at an office drops to 5, 10 or 20 minutes. The server checks after every 5-minute step. The app then asks for new alerts every 20 seconds while it is open, and about every 15 minutes when it is closed, the shortest interval Android allows.

## How it works

```mermaid
flowchart LR
    A[Android app<br/>Kotlin + Compose] -->|HTTPS or HTTP + JWT| B[Spring Boot API]
    B --> C[(PostgreSQL)]
    S[Scheduler every 5 min] -->|new snapshots, due alerts| C
    B --- S
    A -->|map tiles| M[OpenFreeMap]
```

**The simulator.** Every 5 minutes, for every location, a small queue model runs one step:

1. Arrivals are random (Poisson) around a rate that depends on the **weekday**, the **hour**, and some noise.
2. The open counters serve people at the location's average service time.
3. New queue = max(0, old queue + arrivals - served), capped for safety.
4. When the office is closed, the queue is emptied and nobody arrives.

The result is stored as a snapshot, labeled `SIMULATED`. On startup, the backend fills any missing 5-minute slots (up to 28 days back), and a database constraint prevents duplicates, so restarts are safe.

**The waiting time** shown to users is the classic formula:

```text
wait = people waiting x average service minutes / open counters
```


## Tech stack

| Layer | Tools |
|---|---|
| Android | Kotlin, Jetpack Compose, Material 3, MVVM, Navigation Compose, Retrofit 3, kotlinx.serialization, DataStore, Android Keystore (AES-GCM), WorkManager, MapLibre |
| Backend | Java 17, Spring Boot 4, Spring Security (JWT with HS256), Spring Data JPA, JdbcTemplate, Flyway, springdoc (Swagger UI), JUnit 5 |
| Database | PostgreSQL 18 |
| Tooling | Android Studio, Maven wrapper, Gradle, Git |

## Quick start

**1. Database**

```sql
CREATE USER queuezero WITH PASSWORD '<choose-a-password>';
CREATE DATABASE queuezero OWNER queuezero;
```

**2. Backend** (listens on port 8081)

```powershell
cd backend
$env:QZ_DB_PASSWORD = "<the-password-you-chose>"
.\mvnw.cmd spring-boot:run
```

Flyway creates the tables and the demo data on the first start. Swagger UI is at `http://localhost:8081/swagger-ui/index.html`. Settings can be overridden with environment variables: `QZ_DB_URL`, `QZ_DB_USER`, `QZ_DB_PASSWORD`, and `QZ_JWT_SECRET` (at least 32 characters; set your own outside local development).

**3. Android app**

Open the `android` folder in Android Studio, start an emulator, and run the app. The emulator reaches your computer at `10.0.2.2`, which is already configured in `ApiConfig.kt`.

Notes:

- On **Android 17**, an app that targets API 37 needs the `ACCESS_LOCAL_NETWORK` permission to talk to a backend on a local address. The app requests it at launch: tap **Allow**.
- On a **physical phone**, turn on USB debugging, connect the cable, and run `adb -d reverse tcp:8081 tcp:8081` (again after each reconnection). The app then reaches your computer through the cable.

**Tests** (no database needed, they start a temporary one)

```powershell
cd backend
.\mvnw.cmd test

cd ..\android
.\gradlew.bat testDebugUnitTest
```

**4. Try it**

1. Create an account in the app and tap **Explore locations**.
2. Tap **Show on map**, choose an office, and open its page.
3. Tap **Add to favorites** to see its wait on the home page.
4. Tap **20 min** under "Tell me when the wait is short" and allow notifications. If the office is open and the wait is already that short, the notification arrives within seconds.

Most offices are open Monday to Friday from 8:00 to 17:00 and Saturday until 12:00. The hospital and the clinic are open every day from 7:00 to 21:00 (Tunis time).

If the computer runs out of memory, limit the backend before starting it: `$env:JAVA_TOOL_OPTIONS = "-Xmx384m -XX:+UseSerialGC"`.

## API overview

| Method | Path | Auth | Description |
|---|---|---|---|
| POST | `/api/auth/register` | public | Create an account |
| POST | `/api/auth/login` | public | Get a JWT (30 minutes) |
| GET | `/api/auth/me` | user | Current profile |
| GET | `/api/categories` | public | Categories |
| GET | `/api/locations` | public | Search and filter locations |
| GET | `/api/locations/{id}` | public | Details and opening hours |
| GET | `/api/locations/{id}/queue/current` | user | Latest queue snapshot |
| GET | `/api/locations/{id}/queue/history` | user | Averaged history for charts |
| GET | `/api/locations/{id}/prediction` | user | Current wait compared with the usual wait |
| GET | `/api/locations/{id}/prediction/forecast` | user | Expected waits for the next hours |
| GET | `/api/locations/{id}/statistics` | user | Typical wait per hour, peak hours, best times |
| GET | `/api/locations/{id}/prediction/evaluation` | user | Prediction accuracy on simulated data |
| GET | `/api/favorites` | user | Saved locations with their current wait |
| PUT | `/api/favorites/{locationId}` | user | Save a location |
| DELETE | `/api/favorites/{locationId}` | user | Remove a saved location |

All errors share one format: `{"error": {"code": "...", "message": "..."}}`.

## Project structure

```text
queuezero/
backend/ Spring Boot API
src/main/java/com/queuezero/backend/
auth/ register, login, JWT
category/ categories
location/ locations and opening hours
queue/ current queue and history
favorite/ saved locations
alert/ waiting time alerts and notifications
prediction/ typical waits, forecast, statistics, accuracy check
simulation/ queue model, scheduler, backfill
config/ security and JWT beans
web/ error handling
src/main/resources/db/migration/ Flyway scripts (V1 to V8)
android/ Kotlin + Compose app
app/src/main/java/com/queuezero/app/
data/ API, token storage, repositories
notifications/ alert checks and phone notifications
ui/ screens, view models, navigation
docs/ screenshots
```


## Security choices

- Passwords are hashed with BCrypt and never returned by the API.
- JWTs expire after 30 minutes. The app renews them with a 30-day refresh token, which logging out ends at once; the server stores only its SHA-256 hash.
- Login errors are identical for a wrong email and a wrong password, and the server spends similar time on both.
- The tokens are stored on the phone encrypted with an AES-GCM key that lives in the Android Keystore.
- Plain HTTP is allowed only for the emulator address and for localhost (a phone on a USB cable); everything else must use HTTPS.
- Schema changes go through versioned migrations; Hibernate only validates the schema.

## Roadmap

- [x] Database schema, demo locations, and simulation profiles
- [x] Queue simulator with scheduler and safe restarts
- [x] Authentication with JWT
- [x] Android: login, registration, explore, location details, live queue, history chart
- [x] Backend: statistical prediction, forecast, peak hours, best times to visit
- [x] Android: prediction, forecast and best times on the location page
- [x] Favorites
- [x] Notifications
- [x] Map view

Possible extensions:

- [ ] Simulator admin dashboard
- [ ] Hilt, rate limiting, and a wider test suite
- [ ] Docker Compose deployment
- [ ] A Python machine-learning prediction service compared against the statistical baseline (MAE, RMSE, intervals, explainability)
- [ ] A natural-language assistant that answers only from the app's own APIs

## Screenshots

| Login | Explore | Location details |
|---|---|---|
| ![login](docs/screenshots/login.png) | ![explore](docs/screenshots/explore.png) | ![details](docs/screenshots/details.png) |

## Author

Built by Ghada Ben Nasr as a final-year computer science project.

