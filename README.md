# Level Up Backend

Level Up is a REST backend for daily strength-workout tracking, nutrition logging and fitness analytics. It includes reusable exercises, workouts and sets, exercise-level personal records, personalized training programmes, daily nutrition aggregates, progression history and dashboard metrics.

## Architecture and stack

Java 21, Spring Boot 3, Spring Web, Spring Security, Spring Data JPA, PostgreSQL, Flyway and Maven. This is a layered modular monolith: controllers handle HTTP, services own business rules, repositories handle persistence, and DTO records define API contracts. The `analytics` and `pr` packages own analysis and records separately from workout CRUD. Stateless bearer-token authentication is used for API requests, with per-user resource ownership enforced in the services.

All measurement values use `BigDecimal`. The e1RM calculator is an injectable component using Epley: `weight * (1 + reps / 30)`, rounded to two decimal places. PR history records a new row only when a working set exceeds the prior best of that type for the same user and exercise. Maximum reps is the highest reps in a single working set; volume PR is the highest single-set `weight × reps`. Warmups do not count toward PRs or working-set volume. Workout totals include all exercises and working sets; average RPE/RIR are null if none were recorded.

## Local setup

Requirements: Docker with Compose and Java 21/Maven if running outside containers. Configure the local environment file and start PostgreSQL and the backend:

```sh
cp .env.example .env
# Change DB_PASSWORD and configure Central Auth for your environment.
docker compose up --build
```

Alternatively start only the local database with `docker compose up -d postgres`, then run `SPRING_PROFILES_ACTIVE=local mvn spring-boot:run`. Local database credentials and the JWT signing key are read from `.env`; copy `.env.example` to `.env` and replace its placeholders. Docker Compose loads `.env` automatically. When running Maven directly, export the variables from `.env` in your shell or configure them in your IDE run configuration. Generate the local signing key with `openssl rand -base64 32`. The application is available at `http://localhost:8080`; Swagger UI is at `/swagger-ui.html` and OpenAPI JSON at `/v3/api-docs`.

## Environment and database

See [OPERATIONS.md](OPERATIONS.md) for staging/production settings, controlled migrations, health/metrics and the release checklist.

`application.yml` contains common safe defaults and selects `local` as the default profile. `application-local.yml` connects to local Postgres. `application-prod.yml` requires production database host, port, database, user and password variables. Never commit `.env` or production credentials. Render's PostgreSQL internal connection values should be provided through its environment settings.

| Variable | Local example / purpose |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `local` or `prod` |
| `DATABASE_URL` | Optional full JDBC URL; otherwise `DB_HOST`, `DB_PORT`, and `DB_NAME` are composed for PostgreSQL. |
| `DATABASE_USERNAME` / `DATABASE_PASSWORD` | Preferred database credentials; `DB_USERNAME` / `DB_PASSWORD` remain supported. |
| `DB_HOST` | `localhost` for host-run application; Compose overrides to `postgres` when `DATABASE_URL` is unset. |
| `DB_PORT` | `5432` |
| `DB_NAME` | `levelup` |
| `CENTRAL_AUTH_BASE_URL` | Central Auth service base URL used for server-side signup; local Docker defaults to `http://host.docker.internal:8081`. |
| `AUTH_ISSUER` | Expected Central Auth JWT issuer; defaults to `https://auth.example.com`. |
| `AUTH_JWKS_URI` | Trusted Central Auth public-key set URI; defaults to `https://auth.example.com/.well-known/jwks.json`. |
| `AUTH_ALLOWED_AUDIENCES` | Exact comma-separated audiences accepted by LevelUp; defaults to `LEVELUP,levelup-web`. |
| `SERVER_PORT` | `8080` |
| `CORS_ALLOWED_ORIGINS` | Optional comma-separated allowed origins; `FRONTEND_URL` remains the single-origin fallback. |
| `FRONTEND_URL` | Local `http://localhost:5173`; production defaults to `https://level-up-frontend-rho.vercel.app`. |

Flyway migrations under `src/main/resources/db/migration` are the schema source of truth. Hibernate runs with `ddl-auto=validate`; it does not create or update production tables. A named Docker volume retains local PostgreSQL data.

Existing users created before password authentication retain their fitness data, but their new `password_hash` is empty and they cannot log in until provisioned through a separately verified account-recovery process. Do not assign a password to a legacy account based only on an unverified email address.

## REST API

The existing authentication, workout, exercise, PR and analytics endpoints remain under `/api/v1`.
Additional implementation endpoints include:

- `GET /api/v1/users/me`
- `GET/PUT /api/v1/profile` (also available at `/api/v1/users/me/profile`)
- `POST /api/v1/programmes/generate`
- `POST /api/v1/programmes/{id}/activate`
- `GET /api/v1/programmes/active`
- `GET /api/v1/programmes/history`
- `GET /api/v1/schedules`
- `POST /api/v1/schedules/{id}/start`
- `POST /api/v1/schedules/{id}/reschedule`
- `POST /api/v1/schedules/{id}/complete`
- `POST /api/v1/schedules/{id}/miss`
- `GET /api/v1/schedules/adherence`
- `PUT/GET/DELETE /api/v1/body-weight`
- `PUT/GET/DELETE /api/v1/nutrition`
- `GET /api/v1/nutrition/daily?date=YYYY-MM-DD`
- `POST /api/v1/nutrition/daily` and `PUT /api/v1/nutrition/daily/{date}`
- `POST /api/v1/nutrition/daily/{date}/meals` and `DELETE /api/v1/nutrition/meals/{id}`
- `POST /api/v1/nutrition/copy-previous`
- `GET /api/v1/analytics/workouts?from=YYYY-MM-DD&to=YYYY-MM-DD&interval=DAILY|WEEKLY|MONTHLY`
- `GET /api/v1/analytics/nutrition?from=YYYY-MM-DD&to=YYYY-MM-DD`
- `GET /api/v1/analytics/reports/weekly`
- `GET /api/v1/analytics/reports/monthly`
- `GET /api/v1/analytics/exercises/{exerciseId}/classification`
- `POST /api/v1/programmes/{id}/complete`
- `POST /api/v1/programmes/adaptive/analyze`
- `GET /api/v1/programmes/modifications`
- `GET /api/v1/programmes/modifications/pending`
- `POST /api/v1/programmes/modifications/{id}/approve`
- `POST /api/v1/programmes/modifications/{id}/reject`
- `GET /api/v1/programmes/coaching/explanation`
- `PUT /api/v1/exercises/{id}`
- `GET /api/v1/exercises/filter`

All training endpoints are under `/api/v1`. UUIDs are used for identifiers. JSON date fields use ISO-8601 (`YYYY-MM-DD` for workout dates and UTC instants for timestamps). Validation failures use the common API error response.

### Fitness profile

`GET /api/v1/profile` (also `/api/v1/users/me/profile`) returns the authenticated user's profile. `PUT /api/v1/profile` updates it; neither route accepts a user ID because identity comes from the bearer token. Signups receive a default profile, and the database migration initializes profiles for existing accounts. Defaults include `Asia/Kolkata`, `GENERAL_FITNESS`, `BEGINNER`, three preferred training days, and empty equipment, secondary-goal, muscle-priority, and restriction lists.

The PUT body is:

```json
{
  "primaryGoal": "STRENGTH",
  "experienceLevel": "INTERMEDIATE",
  "ageYears": 30,
  "heightCm": 175,
  "yearsTraining": 4.5,
  "monthsTraining": 0,
  "trainingFrequency": 3,
  "currentTrainingFrequency": 3,
  "workoutDurationMinutes": 60,
  "gymEnvironment": "COMMERCIAL_GYM",
  "timezone": "Asia/Kolkata",
  "squatFamiliarity": "FAMILIAR",
  "benchPressFamiliarity": "FAMILIAR",
  "deadliftFamiliarity": "FAMILIAR",
  "overheadPressFamiliarity": "FAMILIAR",
  "currentProgrammeStatus": "ACTIVE",
  "injuryOrMovementNotes": null,
  "preferredTrainingDays": ["MONDAY", "WEDNESDAY", "FRIDAY"],
  "equipment": ["Barbell"],
  "secondaryGoals": [{"goal": "MUSCLE_BUILDING", "priority": 2, "primary": false}],
  "musclePriorities": [{"muscleGroup": "Back", "priority": 4}],
  "restrictions": []
}
```

`ageYears`, `heightCm`, `yearsTraining`, `currentTrainingFrequency`, familiarity/status fields, and `injuryOrMovementNotes` may be null as allowed by validation. `timezone` must be a valid IANA timezone such as `Asia/Kolkata`. Preferred training-day count must equal `trainingFrequency`. The response includes `id`, `userId`, the profile fields above, and the resolved lists `preferredTrainingDays`, `equipment`, `secondaryGoals`, `musclePriorities`, and `restrictions`.

### Daily nutrition

`GET /api/v1/nutrition/daily?date=YYYY-MM-DD` returns a daily record for the authenticated user. `date` is required and must be an ISO-8601 calendar date (`YYYY-MM-DD`); invalid or missing values return `400`. A date with no meals or daily aggregate returns `200` with zero consumed totals and an empty `meals` array. Dates are calendar dates, not instants: the backend does not shift the requested date to or from UTC. Meal entries are assigned to the date in the URL. When choosing a date for “today”, the frontend should use the user's configured profile timezone.

The response schema is:

```json
{
  "type": "object",
  "required": ["date", "consumed", "goals", "meals"],
  "properties": {
    "date": { "type": "string", "format": "date" },
    "consumed": {
      "type": "object",
      "required": ["calories", "protein", "carbohydrates", "fat", "fibre"],
      "properties": {
        "calories": { "type": "number" },
        "protein": { "type": "number" },
        "carbohydrates": { "type": "number" },
        "fat": { "type": "number" },
        "fibre": { "type": "number" }
      }
    },
    "goals": {
      "type": "object",
      "required": ["calories", "protein", "carbohydrates", "fat", "fibre"],
      "properties": {
        "calories": { "type": ["number", "null"] },
        "protein": { "type": ["number", "null"] },
        "carbohydrates": { "type": ["number", "null"] },
        "fat": { "type": ["number", "null"] },
        "fibre": { "type": ["number", "null"] }
      }
    },
    "meals": {
      "type": "array",
      "items": {
        "type": "object",
        "required": ["id", "name", "foods"],
        "properties": {
          "id": { "type": "string", "format": "uuid" },
          "name": { "type": "string" },
          "foods": {
            "type": "array",
            "items": {
              "type": "object",
              "required": ["id", "name", "servingSize", "calories", "protein", "carbohydrates", "fat", "fibre"],
              "properties": {
                "id": { "type": "string", "format": "uuid" },
                "name": { "type": "string" },
                "servingSize": { "type": ["string", "null"] },
                "calories": { "type": "number" },
                "protein": { "type": "number" },
                "carbohydrates": { "type": "number" },
                "fat": { "type": "number" },
                "fibre": { "type": "number" }
              }
            }
          }
        }
      }
    }
  }
}
```

Example response:

```json
{
  "date": "2026-12-27",
  "consumed": { "calories": 190, "protein": 7, "carbohydrates": 33, "fat": 3.5, "fibre": 5 },
  "goals": { "calories": null, "protein": null, "carbohydrates": null, "fat": null, "fibre": null },
  "meals": [
    {
      "id": "550e8400-e29b-41d4-a716-446655440000",
      "name": "Breakfast",
      "foods": [
        {
          "id": "550e8400-e29b-41d4-a716-446655440001",
          "name": "Oats",
          "servingSize": "50 g",
          "calories": 190,
          "protein": 7,
          "carbohydrates": 33,
          "fat": 3.5,
          "fibre": 5
        }
      ]
    }
  ]
}
```

Nutrition goals are returned as `null` until the backend has a source for them. Consumed totals are summed from a day's food entries when present; if there are none, the existing daily aggregate is returned, or zero totals if neither exists. The legacy `POST /api/v1/nutrition/daily` and `PUT /api/v1/nutrition/daily/{date}` aggregate APIs remain available.

Meals can be logged with `POST /api/v1/nutrition/daily/{date}/meals` using a required meal `name` and a non-empty `foods` array. Each food requires `name`, `calories`, `protein`, `carbohydrates`, `fat`, and `fibre`; `servingSize` is optional. `DELETE /api/v1/nutrition/meals/{id}` deletes a meal and its food entries. Both routes require the same authentication and user ownership checks as the daily GET. Send `Authorization: Bearer <accessToken>`; missing, invalid, or expired tokens return `401`.

### Authentication

| Method and path | Request / response |
|---|---|
| `POST /api/v1/auth/signup` | `{ "name": "...", "email": "...", "password": "..." }`. Name/email follow validation; password must be 12–72 characters and no more than 72 UTF-8 bytes. Email is trimmed and lower-cased. LevelUp provisions a Central Auth `LEVELUP` identity and local account, then returns `201` with no body. |
| `POST /api/v1/auth/login` | Disabled. Authenticate with Central Auth's approved login/SSO flow; send its LevelUp application-scoped bearer token to this API. |

LevelUp does not issue local JWTs or store signup passwords. It validates Central Auth RS256 signatures via JWKS, issuer, expiry, exact audience (`LEVELUP` or `levelup-web` by default), application claim and role list. The Central Auth UUID subject is resolved through `app_user.central_subject` to the existing local UUID before ownership checks run. Unmapped or ambiguous subjects and disabled local accounts fail closed. Public signup always requests only `LEVELUP_USER`; browser role fields are ignored. Exercise catalog mutations require `LEVELUP_CATALOG_MANAGER`, independently enforced by endpoint and service checks. See [MIGRATION.md](MIGRATION.md) for existing-account linking, validation queries, count reporting and rollback.

Every `/api/v1/**` endpoint requires a valid Central Auth token except `POST /api/v1/auth/signup`. User IDs supplied in query parameters or workout request bodies must match the mapped local UUID; a mismatch is rejected with `403`. Access to workouts, exercise sessions/sets, nutrition, profiles, schedules, adaptive records and personal records is limited to the owning user. Missing, invalid, expired, disabled and unmapped tokens return `401`. API documentation routes remain public. The former passwordless `POST /api/v1/users` route is no longer available.

### Request logging

The backend logs each HTTP request with its method, path (without query parameters), response status, duration, and a generated `X-Request-Id` returned in the response. Client-supplied request IDs, request/response bodies, authorization headers, passwords, tokens, and query parameter values are not logged. HTTP 4xx requests log at `WARN`, 5xx at `ERROR`, and other responses at `INFO`.

| Method and path | Purpose / request |
|---|---|
| `GET /exercises` | List exercises alphabetically. |
| `POST /exercises` | Create exercise: `name` required; optional `description`, `muscleGroup`, `equipment`, `movementType`; `compound` boolean. |
| `GET /workouts?userId={uuid}[&from=YYYY-MM-DD&to=YYYY-MM-DD]` | List the authenticated user's workouts, optionally within an inclusive date range. `userId` must match the token subject. Supply both range bounds or neither. |
| `GET /workouts/{id}` | Get workout and nested exercise sessions and sets. |
| `POST /workouts` | Create workout with required `userId`, `workoutDate`, optional `startedAt`, `completedAt`, `name`, `notes`. Completion cannot precede start. |
| `PUT /workouts/{id}` | Replace workout metadata with the same body. The owner cannot change; completed workouts are immutable. |
| `DELETE /workouts/{id}` | Delete workout and its dependent exercise sessions, sets and PR rows. |
| `POST /workouts/{id}/exercises` | Add `{ "exerciseId": "uuid", "exerciseOrder": 1, "notes": "..." }`; order is unique within the workout. |
| `DELETE /workouts/{id}/exercises/{exerciseSessionId}` | Remove a session and its sets and PR rows. |
| `POST /exercise-sessions/{id}/sets` | Create set: `setNumber`, `weight`, `reps` required; optional `rpe` (0–10), `rir` (non-negative), `warmup`, `failure`. Returns any PRs achieved by this set. |
| `PUT /sets/{id}` | Replace set fields with the same request shape; recalculates the set's PRs. |
| `DELETE /sets/{id}` | Remove set and its PR rows. |
| `GET /prs?userId={uuid}` | List a user's PR history. |
| `GET /prs/exercises/{exerciseId}?userId={uuid}` | List PR history for an exercise and user. Types: `MAX_WEIGHT`, `MAX_REPS`, `ESTIMATED_ONE_REP_MAX`, `VOLUME`. |
| `GET /analytics/daily?workoutId={uuid}` | Analyze a completed workout: exercise counts/breakdowns, working/warmup sets, reps, volume, average RPE/RIR, PRs and best set e1RMs. |
| `GET /analytics/exercises/{exerciseId}?userId={uuid}` | Exercise progression summary and chart history grouped by session date. Includes sessions, working sets, volume, best weight/reps/e1RM, latest e1RM and PR count. |
| `GET /analytics/dashboard[?userId={uuid}]` | Workout/completion totals, weekly frequency, total working-set volume, distinct exercises, latest body weight, today's nutrition, recent PRs and a 30-day volume trend. The optional `userId` must match the authenticated user. |
| `GET /analytics/workouts[?from=YYYY-MM-DD&to=YYYY-MM-DD&interval=DAILY]` | Chart-ready completed-workout frequency, working sets, repetitions and volume. The default range is the last 30 days; weekly buckets start Monday. |
| `GET /analytics/nutrition[?from=YYYY-MM-DD&to=YYYY-MM-DD]` | Daily chart-ready calorie and macro/fibre values plus averages over recorded days. Missing dates have `null` values rather than being treated as zero intake. |
| `GET /nutrition/daily?date=YYYY-MM-DD` | Get a single daily nutrition aggregate. |
| `POST /nutrition/daily` | Create one nutrition aggregate for the request date; duplicate dates return `409 Conflict`. |
| `PUT /nutrition/daily/{date}` | Update an existing date's aggregate; path and request dates must match. |

Example workout set request:

```json
{
  "setNumber": 1,
  "weight": 85.00,
  "reps": 8,
  "rpe": 8.5,
  "rir": 1.5,
  "warmup": false,
  "failure": false
}
```

Errors have the shape `{ "timestamp": "...", "status": 400, "error": "VALIDATION_ERROR", "message": "...", "path": "/api/v1/..." }`. Unexpected server errors return a generic message without stack traces.

## Tests and build

```sh
mvn test
mvn verify
docker build -t level-up-backend .
```

Tests cover e1RM and PR calculations, warmup exclusion, date-bucket workout analytics, nutrition averages and missing-day gaps, daily nutrition create/update/copy behavior, authenticated user access, and dashboard aggregation.

## GitHub setup

Create an empty GitHub repository, then from this directory configure its URL and push the initial branch:

```sh
git remote add origin https://github.com/<owner>/<repository>.git
git add .
git commit -m "Initial Level Up backend"
git push -u origin main
```

## Render deployment

Deploy the Dockerfile as a Render Web Service and provision a separate Render PostgreSQL database. Set `SPRING_PROFILES_ACTIVE=prod`, database connection settings, `CENTRAL_AUTH_BASE_URL`, `AUTH_ISSUER`, `AUTH_JWKS_URI` and `AUTH_ALLOWED_AUDIENCES` in the environment. Production Central Auth and JWKS endpoints must be trusted HTTPS endpoints; never configure a test key or local issuer in production. Optionally set `CORS_ALLOWED_ORIGINS`. The default CORS origin is `https://level-up-frontend-rho.vercel.app`. Use the database's private/internal host where available, and do not add PostgreSQL to the application container. The server listens on Render's `PORT` when provided (otherwise `SERVER_PORT`, defaulting to `8080`). Flyway applies pending migrations when the application starts. Configure a health-check path appropriate to your deployment (for example `/v3/api-docs`).
