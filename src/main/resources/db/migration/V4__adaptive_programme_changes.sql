CREATE TABLE programme_modification (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    programme_id UUID NOT NULL REFERENCES training_programme(id) ON DELETE CASCADE,
    status VARCHAR(24) NOT NULL,
    change_type VARCHAR(32) NOT NULL,
    rationale VARCHAR(2000) NOT NULL,
    proposed_changes TEXT NOT NULL,
    requires_approval BOOLEAN NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    resolved_at TIMESTAMPTZ
);

CREATE INDEX idx_programme_modification_user_status
    ON programme_modification(user_id, status);

CREATE TABLE adaptive_observation (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    programme_id UUID REFERENCES training_programme(id) ON DELETE CASCADE,
    exercise_id UUID REFERENCES exercise(id),
    observation_type VARCHAR(32) NOT NULL,
    observation_value NUMERIC(12,4),
    observation_text VARCHAR(2000),
    observed_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_adaptive_observation_user_date
    ON adaptive_observation(user_id, observed_at);
