package com.queuezero.backend.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Long random tokens that can be exchanged for a new JWT. The database only ever sees their hash. */
@Repository
public class RefreshTokenRepository {

    private final JdbcTemplate jdbc;
    private final int expirationDays;
    private final SecureRandom random = new SecureRandom();

    public RefreshTokenRepository(DataSource dataSource,
                                  @Value("${queuezero.security.refresh.expiration-days:30}") int expirationDays) {
        this.jdbc = new JdbcTemplate(dataSource);
        this.expirationDays = expirationDays;
    }

    public String create(long userId) {
        jdbc.update("DELETE FROM refresh_tokens WHERE user_id = ? AND expires_at <= now()", userId);
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        jdbc.update("""
                INSERT INTO refresh_tokens (token_hash, user_id, expires_at)
                VALUES (?, ?, now() + make_interval(days => ?))
                """, hash(token), userId, expirationDays);
        return token;
    }

    /** The owner of the token, or nothing when it is unknown, expired or logged out. */
    public Optional<Long> findUserId(String token) {
        List<Long> ids = jdbc.queryForList(
                "SELECT user_id FROM refresh_tokens WHERE token_hash = ? AND expires_at > now()",
                Long.class, hash(token));
        return ids.stream().findFirst();
    }

    public void delete(String token) {
        jdbc.update("DELETE FROM refresh_tokens WHERE token_hash = ?", hash(token));
    }

    private static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Every Java version includes SHA-256", e);
        }
    }
}
