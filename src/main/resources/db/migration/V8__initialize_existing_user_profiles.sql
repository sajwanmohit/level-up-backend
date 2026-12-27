INSERT INTO fitness_profile (
    id, user_id, primary_goal, experience_level, years_training, months_training,
    training_frequency, workout_duration_minutes, gym_environment, timezone,
    created_at, updated_at
)
SELECT gen_random_uuid(), u.id, 'GENERAL_FITNESS', 'BEGINNER', 0, 0,
       3, 60, 'COMMERCIAL_GYM', 'Asia/Kolkata', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM app_user u
WHERE NOT EXISTS (
    SELECT 1 FROM fitness_profile p WHERE p.user_id = u.id
);

UPDATE fitness_profile p
SET timezone = 'Asia/Kolkata'
WHERE NOT EXISTS (
    SELECT 1 FROM pg_timezone_names tz WHERE tz.name = p.timezone
);

INSERT INTO fitness_goal (id, profile_id, goal, priority, is_primary)
SELECT gen_random_uuid(), p.id, p.primary_goal, 1, TRUE
FROM fitness_profile p
WHERE NOT EXISTS (
    SELECT 1 FROM fitness_goal g WHERE g.profile_id = p.id AND g.is_primary = TRUE
);

INSERT INTO preferred_training_day (id, profile_id, day_of_week)
SELECT gen_random_uuid(), p.id, days.day_of_week
FROM fitness_profile p
CROSS JOIN (VALUES ('MONDAY'), ('WEDNESDAY'), ('FRIDAY')) AS days(day_of_week)
WHERE NOT EXISTS (
    SELECT 1 FROM preferred_training_day d WHERE d.profile_id = p.id
);
