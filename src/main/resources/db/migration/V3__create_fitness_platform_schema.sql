CREATE TABLE fitness_profile (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL UNIQUE REFERENCES app_user(id) ON DELETE CASCADE,
    primary_goal VARCHAR(32) NOT NULL,
    experience_level VARCHAR(24) NOT NULL,
    years_training NUMERIC(4,1) NOT NULL DEFAULT 0,
    months_training INTEGER NOT NULL DEFAULT 0,
    training_frequency INTEGER NOT NULL CHECK (training_frequency BETWEEN 2 AND 6),
    current_training_frequency INTEGER,
    workout_duration_minutes INTEGER NOT NULL CHECK (workout_duration_minutes BETWEEN 15 AND 300),
    gym_environment VARCHAR(24) NOT NULL,
    timezone VARCHAR(64) NOT NULL,
    squat_familiarity VARCHAR(24),
    bench_press_familiarity VARCHAR(24),
    deadlift_familiarity VARCHAR(24),
    overhead_press_familiarity VARCHAR(24),
    current_programme_status VARCHAR(32),
    injury_or_movement_notes VARCHAR(2000),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE fitness_goal (
    id UUID PRIMARY KEY,
    profile_id UUID NOT NULL REFERENCES fitness_profile(id) ON DELETE CASCADE,
    goal VARCHAR(32) NOT NULL,
    priority INTEGER NOT NULL CHECK (priority >= 1),
    is_primary BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uk_fitness_goal_profile_goal UNIQUE (profile_id, goal)
);

CREATE TABLE preferred_training_day (
    id UUID PRIMARY KEY,
    profile_id UUID NOT NULL REFERENCES fitness_profile(id) ON DELETE CASCADE,
    day_of_week VARCHAR(9) NOT NULL,
    CONSTRAINT uk_preferred_day UNIQUE (profile_id, day_of_week)
);

CREATE TABLE equipment_preference (
    id UUID PRIMARY KEY,
    profile_id UUID NOT NULL REFERENCES fitness_profile(id) ON DELETE CASCADE,
    equipment VARCHAR(80) NOT NULL,
    CONSTRAINT uk_equipment_preference UNIQUE (profile_id, equipment)
);

CREATE TABLE muscle_priority (
    id UUID PRIMARY KEY,
    profile_id UUID NOT NULL REFERENCES fitness_profile(id) ON DELETE CASCADE,
    muscle_group VARCHAR(80) NOT NULL,
    priority INTEGER NOT NULL CHECK (priority BETWEEN 1 AND 5),
    CONSTRAINT uk_muscle_priority UNIQUE (profile_id, muscle_group)
);

CREATE TABLE movement_restriction (
    id UUID PRIMARY KEY,
    profile_id UUID NOT NULL REFERENCES fitness_profile(id) ON DELETE CASCADE,
    exercise_id UUID REFERENCES exercise(id),
    restriction_text VARCHAR(1000),
    CONSTRAINT ck_movement_restriction_content CHECK (
        exercise_id IS NOT NULL OR restriction_text IS NOT NULL
    )
);

ALTER TABLE exercise
    ADD COLUMN secondary_muscle_groups VARCHAR(500),
    ADD COLUMN movement_pattern VARCHAR(40),
    ADD COLUMN difficulty VARCHAR(24),
    ADD COLUMN execution_instructions VARCHAR(4000),
    ADD COLUMN media_provider VARCHAR(80),
    ADD COLUMN media_reference VARCHAR(500);

CREATE TABLE training_programme (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    name VARCHAR(160) NOT NULL,
    status VARCHAR(24) NOT NULL,
    version INTEGER NOT NULL CHECK (version > 0),
    start_date DATE,
    end_date DATE,
    duration_weeks INTEGER NOT NULL CHECK (duration_weeks BETWEEN 1 AND 52),
    generation_inputs TEXT NOT NULL,
    change_rationale VARCHAR(2000),
    parent_programme_id UUID REFERENCES training_programme(id),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_programme_user_version UNIQUE (user_id, version),
    CONSTRAINT ck_programme_dates CHECK (end_date IS NULL OR start_date IS NULL OR end_date >= start_date)
);
CREATE INDEX idx_programme_user_status ON training_programme(user_id, status);

CREATE TABLE programme_week (
    id UUID PRIMARY KEY,
    programme_id UUID NOT NULL REFERENCES training_programme(id) ON DELETE CASCADE,
    week_number INTEGER NOT NULL CHECK (week_number > 0),
    phase VARCHAR(80),
    CONSTRAINT uk_programme_week UNIQUE (programme_id, week_number)
);

CREATE TABLE programme_day (
    id UUID PRIMARY KEY,
    programme_week_id UUID NOT NULL REFERENCES programme_week(id) ON DELETE CASCADE,
    day_of_week VARCHAR(9) NOT NULL,
    name VARCHAR(160),
    notes VARCHAR(2000),
    CONSTRAINT uk_programme_day UNIQUE (programme_week_id, day_of_week)
);

CREATE TABLE programme_exercise (
    id UUID PRIMARY KEY,
    programme_day_id UUID NOT NULL REFERENCES programme_day(id) ON DELETE CASCADE,
    exercise_id UUID NOT NULL REFERENCES exercise(id),
    exercise_order INTEGER NOT NULL CHECK (exercise_order > 0),
    target_sets INTEGER NOT NULL CHECK (target_sets > 0),
    target_reps_min INTEGER NOT NULL CHECK (target_reps_min > 0),
    target_reps_max INTEGER NOT NULL CHECK (target_reps_max >= target_reps_min),
    rest_seconds INTEGER NOT NULL CHECK (rest_seconds >= 0),
    target_rpe NUMERIC(4,2),
    target_rir NUMERIC(4,2),
    progression_target VARCHAR(2000),
    CONSTRAINT uk_programme_exercise_order UNIQUE (programme_day_id, exercise_order)
);

CREATE TABLE scheduled_workout (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    programme_day_id UUID REFERENCES programme_day(id),
    performed_workout_id UUID REFERENCES workout(id),
    original_date DATE NOT NULL,
    rescheduled_date DATE,
    status VARCHAR(24) NOT NULL,
    timezone VARCHAR(64) NOT NULL,
    week_start DATE NOT NULL,
    name VARCHAR(160),
    notes VARCHAR(2000),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_scheduled_workout_user_date ON scheduled_workout(user_id, week_start, original_date);

CREATE TABLE body_weight_entry (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    entry_date DATE NOT NULL,
    weight NUMERIC(7,2) NOT NULL CHECK (weight > 0),
    unit VARCHAR(8) NOT NULL CHECK (unit IN ('KG', 'LB')),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_body_weight_week UNIQUE (user_id, entry_date)
);
CREATE INDEX idx_body_weight_user_date ON body_weight_entry(user_id, entry_date);

CREATE TABLE nutrition_log (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    log_date DATE NOT NULL,
    calories NUMERIC(9,2) NOT NULL CHECK (calories >= 0),
    protein NUMERIC(9,2) NOT NULL CHECK (protein >= 0),
    carbohydrates NUMERIC(9,2) NOT NULL CHECK (carbohydrates >= 0),
    fats NUMERIC(9,2) NOT NULL CHECK (fats >= 0),
    fibre NUMERIC(9,2) CHECK (fibre >= 0),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_nutrition_user_date UNIQUE (user_id, log_date)
);
CREATE INDEX idx_nutrition_user_date ON nutrition_log(user_id, log_date);
