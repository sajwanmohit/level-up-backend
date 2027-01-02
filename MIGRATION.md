# Central Auth migration

## Audited schema and authentication

The current schema comes from Flyway V1-V8. `app_user.id` is UUID; `email` is required, unique, and normalized to lowercase by V2; `password_hash` was added by V2 and existing hashes are not assumed compatible or verified. The old `AuthService` issued local HS256 tokens with `app_user.id` as `sub`; it did not persist roles. Signup accepted a browser-provided name/email/password and created a local BCrypt hash. Catalog writes had no role check and were available to any authenticated user.

Direct foreign keys from `app_user.id` in the audited migrations:

| Direct owner table | Owned rows / descendants |
|---|---|
| `workout` | `exercise_session` → `workout_set`; `personal_record` references both the owner and a workout set |
| `fitness_profile` | `fitness_goal`, `preferred_training_day`, `equipment_preference`, `muscle_priority`, `movement_restriction` |
| `training_programme` | `programme_week` → `programme_day` → `programme_exercise`; `programme_modification`; `adaptive_observation` |
| `scheduled_workout` | References `programme_day` and optionally a performed `workout` |
| `body_weight_entry` | Directly owned by user |
| `nutrition_log` | Directly owned by user |
| `nutrition_meal` | `nutrition_food_entry` |
| `programme_modification` | Also references its `training_programme` |
| `adaptive_observation` | Also references optional `training_programme` and `exercise` |

`exercise`, programme templates, and their child rows reference shared catalog/programme rows rather than a user directly. V2 normalized existing user emails, but does not prove their verification. The new subject mapping is not inferred from local email; existing users require the explicit verification and conflict review below. No user IDs, business rows, or foreign keys are re-created or moved to Central Auth.

## Central Auth contract

Configure `AUTH_ISSUER`, `AUTH_JWKS_URI`, `AUTH_ALLOWED_AUDIENCES`, and `CENTRAL_AUTH_BASE_URL`. Defaults use the documented Central Auth issuer/JWKS URI and audiences `LEVELUP` (direct application tokens) and `levelup-web` (the registered SSO client). LevelUp independently enforces RS256, signature, issuer, exact single audience, expiry, `application=LEVELUP`, UUID subject and string-array roles. The UUID subject is mapped to exactly one enabled `app_user`; only after validation is the local UUID restored as the application principal so all existing ownership checks continue to use the existing IDs.

`POST /api/v1/auth/signup` retains its request shape but now requires a 12-character minimum compatible with Central Auth. The server submits only `email`, `password`, and fixed `applicationCode=LEVELUP` to Central Auth's public signup route, then uses a server-side Central Auth login response to obtain the central UUID and verify that Central Auth assigned `LEVELUP_USER`. That temporary Central Auth access token is never returned to the browser or stored. No caller-supplied role is forwarded. Local account/profile creation occurs only after central registration and is transactional. The LevelUp `/login` route is disabled: user login/SSO is performed by Central Auth and the resulting application-scoped bearer token is sent directly to LevelUp. Production Central Auth calls and JWKS retrieval must use trusted HTTPS endpoints.

Catalog read routes preserve their prior authenticated behavior. Exercise create, update, and delete now require `LEVELUP_CATALOG_MANAGER` in the validated LevelUp roles, at both the HTTP and service-method layers. No ordinary `LEVELUP_USER` permission is inferred from being authenticated. A catalog delete of an exercise still referenced by workout/programme data is rejected by existing foreign keys.

## Staged account mapping and cutover

1. Back up the database. Record counts and stable IDs for every owner and child table listed above. Apply `V9__add_central_auth_user_mapping.sql`; the change adds only nullable `central_subject` and `enabled` (default true), plus a unique index. Keep Hibernate `ddl-auto=validate`.
2. Produce a protected account inventory. For existing users, verify email with each user using the approved account-recovery procedure and confirm the corresponding Central Auth identity/UUID and approved LevelUp role. Do not copy local password hashes or plaintext passwords. Do not match on email alone, infer from names, or auto-merge duplicates.
3. Resolve duplicate normalized email, duplicate Central Auth identity, unverified email, disabled identity and other ambiguous cases manually. New public signup rejects any existing local email and does not self-link a legacy account. Use an approved administrative account-linking process to update only reviewed `app_user.id` → Central Auth UUID rows.
4. Update mappings in a transaction with a conditional statement and require exactly one returned local UUID per mapping. Roll back the entire batch if a mapping changes zero or multiple rows. For each manually reviewed entry:

   ```sql
   BEGIN;
   UPDATE app_user
   SET central_subject = 'f7c68387-c275-4cf7-9767-e547d11132a5'::uuid
   WHERE id = '995bd21b-5df4-4091-b0bf-d0bc52bc8dcb'::uuid
     AND central_subject IS NULL
   RETURNING id;
   -- Commit only after confirming exactly one returned local UUID.
   COMMIT;
   ```

   The unique index prevents one central subject linking to multiple local accounts while allowing any number of unmapped nulls. Keep disabled LevelUp users disabled.
5. Deploy the central-only backend only after reviewed mappings are loaded. Do not run local-password token issuance and Central Auth token issuance side-by-side. Verify admin/catalog roles, user-owned records, disabled accounts, unknown subjects and direct backend requests before releasing traffic.

Use an operator-maintained conflict ledger to resolve email verification and duplicate cases; it must not contain passwords or tokens. The final deployment report must include `mapped`, `unmapped`, `conflicting`, and `disabled` account counts. `conflicting` counts LevelUp local users with unresolved email/identity review and is not derivable from `app_user`, because that table has no verification/conflict state.

## Validation queries

Run before migration and after mapping; compare every count and ID range and investigate any difference:

```sql
SELECT
    COUNT(*) FILTER (WHERE central_subject IS NOT NULL) AS mapped,
    COUNT(*) FILTER (WHERE central_subject IS NULL) AS unmapped,
    COUNT(*) FILTER (WHERE enabled = FALSE) AS disabled,
    COUNT(*) AS total_users
FROM app_user;

SELECT central_subject, COUNT(*)
FROM app_user
WHERE central_subject IS NOT NULL
GROUP BY central_subject
HAVING COUNT(*) > 1;

SELECT COUNT(*) AS app_user_rows, MIN(id) AS min_id, MAX(id) AS max_id FROM app_user;
SELECT COUNT(*) AS workouts, MIN(id) AS min_id, MAX(id) AS max_id FROM workout;
SELECT COUNT(*) AS exercise_sessions, MIN(id) AS min_id, MAX(id) AS max_id FROM exercise_session;
SELECT COUNT(*) AS workout_sets, MIN(id) AS min_id, MAX(id) AS max_id FROM workout_set;
SELECT COUNT(*) AS personal_records, MIN(id) AS min_id, MAX(id) AS max_id FROM personal_record;
SELECT COUNT(*) AS fitness_profiles, MIN(id) AS min_id, MAX(id) AS max_id FROM fitness_profile;
SELECT COUNT(*) AS fitness_goals FROM fitness_goal;
SELECT COUNT(*) AS preferred_training_days FROM preferred_training_day;
SELECT COUNT(*) AS equipment_preferences FROM equipment_preference;
SELECT COUNT(*) AS muscle_priorities FROM muscle_priority;
SELECT COUNT(*) AS movement_restrictions FROM movement_restriction;
SELECT COUNT(*) AS training_programmes, MIN(id) AS min_id, MAX(id) AS max_id FROM training_programme;
SELECT COUNT(*) AS programme_weeks FROM programme_week;
SELECT COUNT(*) AS programme_days FROM programme_day;
SELECT COUNT(*) AS programme_exercises FROM programme_exercise;
SELECT COUNT(*) AS scheduled_workouts, MIN(id) AS min_id, MAX(id) AS max_id FROM scheduled_workout;
SELECT COUNT(*) AS body_weight_entries, MIN(id) AS min_id, MAX(id) AS max_id FROM body_weight_entry;
SELECT COUNT(*) AS nutrition_logs, MIN(id) AS min_id, MAX(id) AS max_id FROM nutrition_log;
SELECT COUNT(*) AS nutrition_meals, MIN(id) AS min_id, MAX(id) AS max_id FROM nutrition_meal;
SELECT COUNT(*) AS nutrition_food_entries FROM nutrition_food_entry;
SELECT COUNT(*) AS programme_modifications FROM programme_modification;
SELECT COUNT(*) AS adaptive_observations FROM adaptive_observation;
```

Also verify owner links are intact by comparing grouped user/table counts from the pre-migration snapshot with current `user_id` groups. The migration test exercises a pre-existing UUID owner, workout and exercise-session FK chain and verifies the unique mapping behavior; production reports must use actual database counts and must not expose emails or credentials.

## Rollback and deferred cleanup

V9 is additive and leaves `app_user.id`, legacy `password_hash`, all business rows and foreign keys intact. If rollout checks fail, stop traffic and roll back to the previously reviewed application release with a single auth path; freeze signup/linking during rollback and do not configure old and central token issuers to be accepted together. Do not drop mapping data. Retain `password_hash` only through the approved rollback window; after Central Auth cutover is accepted, remove the legacy password column in a separately reviewed migration. The old `JWT_SIGNING_KEY` is no longer read by this version; retain it only in the secret manager through the approved rollback period, never in source control. Do not migrate old hashes to Central Auth without explicit BCrypt compatibility proof; use secure re-enrollment instead.
