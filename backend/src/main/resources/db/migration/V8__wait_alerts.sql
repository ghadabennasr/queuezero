-- V8: "tell me when the wait is short". An alert is deleted when it fires and becomes a notification.
CREATE TABLE wait_alerts (
    user_id     BIGINT      NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    location_id BIGINT      NOT NULL REFERENCES service_locations(id) ON DELETE CASCADE,
    max_minutes INT         NOT NULL CHECK (max_minutes BETWEEN 1 AND 240),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, location_id)
);
