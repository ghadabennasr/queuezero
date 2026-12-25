-- V6: make the demo queues long enough to be worth predicting.
-- At 90% of capacity (V5) people were almost never waiting. At 140% in the busiest hour of the
-- busiest weekday, queues build up during rush hours and clear again when it gets quieter.
UPDATE simulation_profiles
SET base_arrivals_per_hour = round((base_arrivals_per_hour * 1.4 / 0.9)::numeric, 1);

-- Old simulated history no longer matches these rates and would distort the predictions.
-- The backend regenerates the last 28 days the next time it starts.
DELETE FROM queue_snapshots WHERE source = 'SIMULATED';
