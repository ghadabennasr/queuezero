package com.queuezero.backend.prediction;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import javax.sql.DataSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class PredictionRepository {

    private final JdbcTemplate jdbc;

    public PredictionRepository(DataSource dataSource) {
        this.jdbc = new JdbcTemplate(dataSource);
    }

    /**
     * One row per (local day, half hour) with the average waiting time, using only snapshots
     * taken while the location was open. Days are computed in the given time zone.
     */
    public List<HistoricalObservation> observations(long locationId, OffsetDateTime since, String zoneId) {
        return jdbc.query("""
                WITH s AS (
                    SELECT estimated_wait_minutes, captured_at AT TIME ZONE ? AS local_ts
                    FROM queue_snapshots
                    WHERE location_id = ? AND captured_at >= ? AND active_counters > 0
                )
                SELECT local_ts::date AS obs_day,
                       EXTRACT(ISODOW FROM local_ts)::int - 1 AS weekday,
                       (EXTRACT(HOUR FROM local_ts)::int * 60 + EXTRACT(MINUTE FROM local_ts)::int) / 30 AS bucket,
                       avg(estimated_wait_minutes) AS avg_wait
                FROM s
                GROUP BY obs_day, weekday, bucket
                """,
                (rs, rowNum) -> new HistoricalObservation(
                        rs.getObject("obs_day", LocalDate.class),
                        rs.getInt("weekday"),
                        rs.getInt("bucket"),
                        rs.getDouble("avg_wait")),
                zoneId, locationId, since);
    }
}
