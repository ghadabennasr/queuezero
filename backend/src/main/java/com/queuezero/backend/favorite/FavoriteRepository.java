package com.queuezero.backend.favorite;

import java.util.List;
import javax.sql.DataSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class FavoriteRepository {

    private final JdbcTemplate jdbc;

    public FavoriteRepository(DataSource dataSource) {
        this.jdbc = new JdbcTemplate(dataSource);
    }

    public List<FavoriteResponse> findByUser(long userId) {
        return jdbc.query("""
                SELECT l.id, l.name, l.governorate, c.name AS category_name,
                       q.active_counters, q.estimated_wait_minutes
                FROM favorites f
                JOIN service_locations l ON l.id = f.location_id AND l.is_active = true
                JOIN service_categories c ON c.id = l.category_id
                LEFT JOIN LATERAL (
                    SELECT s.active_counters, s.estimated_wait_minutes
                    FROM queue_snapshots s
                    WHERE s.location_id = l.id
                    ORDER BY s.captured_at DESC
                    LIMIT 1
                ) q ON true
                WHERE f.user_id = ?
                ORDER BY l.name
                """,
                (rs, rowNum) -> {
                    boolean open = rs.getInt("active_counters") > 0;
                    Double wait = open ? Math.round(rs.getDouble("estimated_wait_minutes") * 10.0) / 10.0 : null;
                    return new FavoriteResponse(rs.getLong("id"), rs.getString("name"),
                            rs.getString("governorate"), rs.getString("category_name"), open, wait);
                },
                userId);
    }

    /** Saving the same location twice is not an error. */
    public void add(long userId, long locationId) {
        jdbc.update("INSERT INTO favorites (user_id, location_id) VALUES (?, ?) ON CONFLICT DO NOTHING",
                userId, locationId);
    }

    public void remove(long userId, long locationId) {
        jdbc.update("DELETE FROM favorites WHERE user_id = ? AND location_id = ?", userId, locationId);
    }
}
