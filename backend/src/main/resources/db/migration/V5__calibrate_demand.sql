-- V5: calibrate demand so that the busiest hour of the busiest weekday uses about 90% of counter capacity
UPDATE simulation_profiles p
SET base_arrivals_per_hour = round((
        0.9 * (p.active_counters * 60.0 / p.avg_service_minutes)
        / ((SELECT max(w) FROM unnest(p.weekday_factors) AS t1(w))
         * (SELECT max(h) FROM unnest(p.hourly_factors) AS t2(h)))
    )::numeric, 1);
