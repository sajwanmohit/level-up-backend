ALTER TABLE app_user
    ADD COLUMN central_subject UUID;

ALTER TABLE app_user
    ADD COLUMN enabled BOOLEAN NOT NULL DEFAULT TRUE;

CREATE UNIQUE INDEX uk_app_user_central_subject
    ON app_user (central_subject);
