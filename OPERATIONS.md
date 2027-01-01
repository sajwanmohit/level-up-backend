# LevelUp deployment and operations

## Environments and variables

| Setting | Local | Staging / production |
| --- | --- | --- |
| Profile | `SPRING_PROFILES_ACTIVE=local` | Staging: `staging`; production: `prod` |
| Listener | `SERVER_PORT=8080` | Platform `PORT` / `SERVER_PORT` |
| Database | Local Compose PostgreSQL on `DB_PORT=5432` | Neon PostgreSQL over TLS; pooled `-pooler` endpoint for runtime |
| `DB_HOST`, `DB_PORT`, `DB_NAME` | `localhost`, `5432`, `levelup` when running on host | Neon endpoint and database |
| `DATABASE_USERNAME/PASSWORD` | Disposable local values | Managed secret; least-privilege runtime DML user |
| `CENTRAL_AUTH_BASE_URL` | `http://localhost:8081` | Central Auth HTTPS Render service URL |
| `AUTH_ISSUER`, `AUTH_JWKS_URI` | Local Central Auth | Exact trusted HTTPS values |
| `AUTH_ALLOWED_AUDIENCES` | `LEVELUP,levelup-web` | Exact issued LevelUp audiences |
| `CORS_ALLOWED_ORIGINS` | Exact local web origin(s) | Exact HTTPS frontend origins; wildcards are rejected |
| `REDIS_URL` | Local Valkey | Shared Redis/Valkey URL for assertion replay protection |
| `SERVICE_ASSERTION_REQUIRED` | `false` | `true` after Gateway signing and verifier rollout |
| `GATEWAY_ASSERTION_PUBLIC_KEYS` | Unset | Trusted Gateway `kid=base64(X.509 public-key DER)` entries |
| `LEVELUP_CENTRAL_AUTH_ASSERTION_ENABLED` | `false` | `true` for signed LevelUp-to-Central Auth signup/login calls |
| `LEVELUP_ASSERTION_KEY_ID`, `LEVELUP_ASSERTION_PRIVATE_KEY_BASE64` | Unset | LevelUp-only key ID and Base64 PKCS#8 RSA private-key secret |
| `SERVICE_ASSERTION_MAXIMUM_LIFETIME`, `SERVICE_ASSERTION_CLOCK_SKEW`, `SERVICE_ASSERTION_MAXIMUM_BODY_BYTES` | `PT15S`, `PT2S`, `10485760` | Keep aligned with Gateway and verifier configuration |
| `SPRING_FLYWAY_ENABLED` | `true` for local DB | `false` on web instances; reviewed one-off migration only |

The local `.env.example` values are disposable and must not be reused outside local development. Store deployment settings and private keys in server-side managed secrets. Under the current Free Web Service deployment, LevelUp and Central Auth retain public hostnames; requests to `/api/**` require a valid one-time service assertion in addition to the existing user JWT and authorization checks. Assertions do not provide network isolation.

## Database, health and observability

Review migrations and back up before release. Run Flyway once from the approved release using the direct Neon connection and a migration-only DDL role; production web replicas use `SPRING_FLYWAY_ENABLED=false` and a runtime role without schema ownership. Use `sslmode=require`; size `DB_POOL_MAX_SIZE × maximum replicas` within the Neon connection budget with headroom. Use direct database connections for migrations/PITR work and the Neon pooled endpoint for application traffic.

Probe `GET /actuator/health/readiness` and `/actuator/health/liveness`; details are hidden. `/actuator/prometheus` requires `LEVELUP_ADMIN` or `LEVELUP_CATALOG_MANAGER`; keep scrapes on the operations network. Monitor request status/latency, JVM and DB pools, auth failures and 403/5xx patterns. Preserve the generated `X-Request-Id`; never log tokens, passwords, authorization headers, cookies, request bodies or query values.

Confirm Neon backup/PITR retention on the chosen plan and perform a restore into a separate non-production database before release. Validate Flyway state, all existing app user UUIDs, workout/nutrition relationship counts and ownership behavior on the restored copy. Do not test by overwriting production. The restore drill requires deployment-owner access and has not been run here.

## Release checks and known risks

- [ ] Verify Flyway migration first; compare every existing `app_user.id` and user-owned record/FK counts before and after. No local IDs or business rows should be recreated.
- [ ] Test signup role assignment, Central Auth login/SSO, expiry, wrong audience, missing mapping, disabled user, catalog-manager-only writes and cross-user ownership denial.
- [ ] Test direct `/api/**` requests without a valid one-time Gateway assertion are rejected; separately test backend JWT validation, role and ownership checks.
- [ ] Confirm LevelUp's Central Auth signup/login requests include a LevelUp-signed assertion and fail closed when shared Redis cannot register a replay ticket.
- [ ] Check health/readiness, protected metrics, rate-limit behavior, alert delivery, restart behavior and schema-compatible rollback.

The signup endpoint creates a Central Auth identity and a LevelUp local user; existing-email conflicts require explicit account linking. Account linking must use verified normalized email and never merge ambiguous duplicates automatically. Local business data stays in LevelUp. Do not restore local password login or grant catalog roles as a recovery shortcut.
