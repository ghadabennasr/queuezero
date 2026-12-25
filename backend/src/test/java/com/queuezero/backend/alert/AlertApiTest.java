package com.queuezero.backend.alert;

import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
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
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@SpringBootTest(properties = "queuezero.simulation.enabled=false")
@AutoConfigureMockMvc
@Import(EmbeddedDatabaseConfig.class)
class AlertApiTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private AppUserRepository users;
    @Autowired
    private AlertService service;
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
    void anAlertFiresOnceWhenTheWaitDropsToTheLimit() throws Exception {
        snapshot(10, 3, 25);
        setAlert(amira, 10).andExpect(status().isNoContent());
        expectUnread(amira, 0);

        snapshot(5, 3, 10);
        assertEquals(1, service.fireDueAlerts());
        assertEquals(0, service.fireDueAlerts());
        expectUnread(amira, 1)
                .andExpect(jsonPath("$[0].locationId").value(1))
                .andExpect(jsonPath("$[0].body", endsWith(": about 10 min (simulated)")));
        mvc.perform(get("/api/alerts").with(amira)).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void anAlertFiresAtOnceWhenTheWaitIsAlreadyShort() throws Exception {
        snapshot(1, 3, 0.2);
        setAlert(amira, 10);
        expectUnread(amira, 1).andExpect(jsonPath("$[0].body", endsWith(": no wait (simulated)")));
    }

    @Test
    void aClosedOfficeOrOldDataDoesNotFire() throws Exception {
        snapshot(20, 3, 1);
        setAlert(amira, 10);
        expectUnread(amira, 0);

        snapshot(1, 0, 0);
        assertEquals(0, service.fireDueAlerts());
    }

    @Test
    void settingAgainReplacesTheLimitAndRemovingDeletesIt() throws Exception {
        setAlert(amira, 10);
        setAlert(amira, 20);
        mvc.perform(get("/api/alerts").with(amira))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].maxMinutes").value(20));

        mvc.perform(delete("/api/alerts/1").with(amira)).andExpect(status().isNoContent());
        mvc.perform(get("/api/alerts").with(amira)).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void peopleOnlySeeAndMarkTheirOwnNotifications() throws Exception {
        snapshot(1, 3, 5);
        setAlert(amira, 10);
        expectUnread(sami, 0);

        Long id = jdbc.queryForObject("SELECT id FROM notifications", Long.class);
        mvc.perform(put("/api/notifications/" + id + "/read").with(sami)).andExpect(status().isNoContent());
        expectUnread(amira, 1);
        mvc.perform(put("/api/notifications/" + id + "/read").with(amira)).andExpect(status().isNoContent());
        expectUnread(amira, 0);
    }

    @Test
    void wrongRequestsAreRefused() throws Exception {
        setAlert(amira, 0).andExpect(status().isBadRequest());
        mvc.perform(put("/api/alerts/999999").with(amira)
                .contentType(MediaType.APPLICATION_JSON).content("{\"maxMinutes\":10}"))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/notifications/unread")).andExpect(status().isUnauthorized());
    }

    private ResultActions setAlert(RequestPostProcessor user, int maxMinutes) throws Exception {
        return mvc.perform(put("/api/alerts/1").with(user)
                .contentType(MediaType.APPLICATION_JSON).content("{\"maxMinutes\":" + maxMinutes + "}"));
    }

    private ResultActions expectUnread(RequestPostProcessor user, int count) throws Exception {
        return mvc.perform(get("/api/notifications/unread").with(user)).andExpect(jsonPath("$", hasSize(count)));
    }

    private RequestPostProcessor login(String email) {
        Long id = users.save(new AppUser(email, "Test User", "not-a-real-hash", "USER")).getId();
        return jwt().jwt(token -> token.subject(String.valueOf(id)));
    }

    private void snapshot(int minutesAgo, int counters, double wait) {
        jdbc.update("""
                INSERT INTO queue_snapshots (location_id, captured_at, people_waiting, active_counters,
                                             avg_service_minutes, estimated_wait_minutes)
                VALUES (1, now() - make_interval(mins => ?), 5, ?, 4.5, ?)
                """, minutesAgo, counters, wait);
    }
}
