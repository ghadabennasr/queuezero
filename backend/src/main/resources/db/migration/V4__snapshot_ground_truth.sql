-- V4: keep how each simulated snapshot came about (ground truth for prediction evaluation and future ML)
ALTER TABLE queue_snapshots
    ADD COLUMN arrivals                   INT  CHECK (arrivals IS NULL OR arrivals >= 0),
    ADD COLUMN served                     INT  CHECK (served IS NULL OR served >= 0),
    ADD COLUMN expected_arrivals_per_hour REAL CHECK (expected_arrivals_per_hour IS NULL OR expected_arrivals_per_hour >= 0);
