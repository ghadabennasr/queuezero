package com.queuezero.backend.favorite;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.queuezero.backend.EmbeddedDatabaseConfig;
import com.queuezero.backend.auth.AppUser;
import com.queuezero.backend.auth.AppUserRepository;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@SpringBootTest(properties = "queuezero.simulation.enabled=false")
@AutoConfigureMockMvc
@Import(EmbeddedDatabaseConfig.class)
class FavoriteApiTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private AppUserRepository users;
    @Autowired
    private DataSource dataSource;

    private JdbcTemplate jdbc;
    private RequestPostProcessor amira;
    private RequestPostProcessor sami;

    @BeforeEach
    void cleanDatabase() {
        jdbc = new JdbcTemplate(dataSource);
        jdbc.update("DELETE FROM users");
        jdbc.update("DELETE FROM queue_snapshots");
        amira = login("amira@example.com");
        sami = login("sami@example.com");
    }

    @Test
    void savingTwiceKeepsOneFavoriteAndRemovingDeletesIt() throws Exception {
        mvc.perform(put("/api/favorites/1").with(amira)).andExpect(status().isNoContent());
        mvc.perform(put("/api/favorites/1").with(amira)).andExpect(status().isNoContent());
        mvc.perform(get("/api/favorites").with(amira))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].open").value(false))
                .andExpect(jsonPath("$[0].estimatedWaitMinutes", nullValue()));

        mvc.perform(delete("/api/favorites/1").with(amira)).andExpect(status().isNoContent());
        mvc.perform(get("/api/favorites").with(amira)).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void usersOnlySeeAndChangeTheirOwnFavorites() throws Exception {
        mvc.perform(put("/api/favorites/1").with(amira)).andExpect(status().isNoContent());
        mvc.perform(delete("/api/favorites/1").with(sami)).andExpect(status().isNoContent());

        mvc.perform(get("/api/favorites").with(sami)).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/favorites").with(amira)).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void showsTheLatestWait() throws Exception {
        snapshot("2026-01-05 09:00+01", 20.0);
        snapshot("2026-01-05 09:05+01", 12.34);
        mvc.perform(put("/api/favorites/1").with(amira)).andExpect(status().isNoContent());

        mvc.perform(get("/api/favorites").with(amira))
                .andExpect(jsonPath("$[0].open").value(true))
                .andExpect(jsonPath("$[0].estimatedWaitMinutes").value(12.3));
    }

    @Test
    void anUnknownLocationCannotBeSaved() throws Exception {
        mvc.perform(put("/api/favorites/999999").with(amira))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.message").value("Location not found"));
    }

    @Test
    void aDeletedAccountCannotSave() throws Exception {
        jdbc.update("DELETE FROM users");
        mvc.perform(put("/api/favorites/1").with(amira)).andExpect(status().isUnauthorized());
    }

    @Test
    void loginIsRequired() throws Exception {
        mvc.perform(get("/api/favorites")).andExpect(status().isUnauthorized());
    }

    private RequestPostProcessor login(String email) {
        Long id = users.save(new AppUser(email, "Test User", "not-a-real-hash", "USER")).getId();
        return jwt().jwt(token -> token.subject(String.valueOf(id)));
    }

    private void snapshot(String time, double wait) {
        jdbc.update("""
                INSERT INTO queue_snapshots (location_id, captured_at, people_waiting, active_counters,
                                             avg_service_minutes, estimated_wait_minutes)
                VALUES (1, ?::timestamptz, 5, 3, 4.5, ?)
                """, time, wait);
    }
}
