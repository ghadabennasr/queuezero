package com.queuezero.backend.alert;

import java.time.OffsetDateTime;
import java.util.List;
import javax.sql.DataSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AlertRepository {

    private final JdbcTemplate jdbc;

    public AlertRepository(DataSource dataSource) {
        this.jdbc = new JdbcTemplate(dataSource);
    }

    public List<AlertResponse> findByUser(long userId) {
        return jdbc.query("SELECT location_id, max_minutes FROM wait_alerts WHERE user_id = ? ORDER BY location_id",
                (rs, rowNum) -> new AlertResponse(rs.getLong("location_id"), rs.getInt("max_minutes")),
                userId);
    }

    /** One alert per person and office: setting it again replaces the limit. */
    public void save(long userId, long locationId, int maxMinutes) {
        jdbc.update("""
                INSERT INTO wait_alerts (user_id, location_id, max_minutes) VALUES (?, ?, ?)
                ON CONFLICT (user_id, location_id) DO UPDATE SET max_minutes = EXCLUDED.max_minutes
                """, userId, locationId, maxMinutes);
    }

    public void delete(long userId, long locationId) {
        jdbc.update("DELETE FROM wait_alerts WHERE user_id = ? AND location_id = ?", userId, locationId);
    }

    /**
     * Turns every alert whose office is open with a short enough wait into a notification.
     * It is one statement, so an alert can neither fire twice nor get lost in between.
     * Old snapshots are ignored: they say nothing about the wait right now.
     */
    public int fireDueAlerts() {
        return jdbc.update("""
                WITH latest AS (
                    SELECT DISTINCT ON (location_id) location_id, active_counters, estimated_wait_minutes
                    FROM queue_snapshots
                    WHERE captured_at > now() - interval '15 minutes'
                    ORDER BY location_id, captured_at DESC
                ), due AS (
                    DELETE FROM wait_alerts a
                    USING latest q, service_locations l
                    WHERE q.location_id = a.location_id
                      AND l.id = a.location_id
                      AND q.active_counters > 0
                      AND q.estimated_wait_minutes <= a.max_minutes
                    RETURNING a.user_id, a.location_id, l.name,
                              round(q.estimated_wait_minutes::numeric) AS minutes
                )
                INSERT INTO notifications (user_id, location_id, title, body)
                SELECT user_id, location_id, 'Short wait right now',
                       name || ': ' || CASE WHEN minutes = 0 THEN 'no wait' ELSE 'about ' || minutes || ' min' END
                            || ' (simulated)'
                FROM due
                """);
    }

    public List<NotificationResponse> findUnread(long userId) {
        return jdbc.query("""
                SELECT id, location_id, title, body, created_at
                FROM notifications
                WHERE user_id = ? AND is_read = false
                ORDER BY created_at DESC, id DESC
                LIMIT 20
                """,
                (rs, rowNum) -> new NotificationResponse(rs.getLong("id"),
                        rs.getObject("location_id", Long.class), rs.getString("title"), rs.getString("body"),
                        rs.getObject("created_at", OffsetDateTime.class)),
                userId);
    }

    public void markRead(long userId, long notificationId) {
        jdbc.update("UPDATE notifications SET is_read = true WHERE id = ? AND user_id = ?", notificationId, userId);
    }
}
