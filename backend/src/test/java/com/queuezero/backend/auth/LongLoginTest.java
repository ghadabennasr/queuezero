package com.queuezero.backend.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.queuezero.backend.EmbeddedDatabaseConfig;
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

@SpringBootTest(properties = "queuezero.simulation.enabled=false")
@AutoConfigureMockMvc
@Import(EmbeddedDatabaseConfig.class)
class LongLoginTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private DataSource dataSource;

    private JdbcTemplate jdbc;
    private String refreshToken;

    @BeforeEach
    void logIn() throws Exception {
        jdbc = new JdbcTemplate(dataSource);
        jdbc.update("DELETE FROM users");
        String account = "{\"email\":\"amira@example.com\",\"fullName\":\"Amira\",\"password\":\"password1\"}";
        send("/api/auth/register", account).andExpect(status().isCreated());
        refreshToken = read(send("/api/auth/login",
                "{\"email\":\"amira@example.com\",\"password\":\"password1\"}"), "$.refreshToken");
    }

    @Test
    void aRefreshTokenGivesANewWorkingAccessToken() throws Exception {
        String access = read(refresh().andExpect(status().isOk()), "$.accessToken");
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + access))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("amira@example.com"));
    }

    @Test
    void theDatabaseDoesNotContainTheTokenItself() {
        assertEquals(1, count("SELECT count(*) FROM refresh_tokens"));
        assertEquals(0, jdbc.queryForObject(
                "SELECT count(*) FROM refresh_tokens WHERE token_hash = ?", Integer.class, refreshToken));
    }

    @Test
    void loggingOutEndsTheLongLogin() throws Exception {
        send("/api/auth/logout", body()).andExpect(status().isNoContent());
        refresh().andExpect(status().isUnauthorized());
    }

    @Test
    void anExpiredTokenIsRefused() throws Exception {
        jdbc.update("UPDATE refresh_tokens SET expires_at = now() - interval '1 second'");
        refresh().andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }

    @Test
    void aMissingOrInventedTokenIsRefused() throws Exception {
        send("/api/auth/refresh", "{}").andExpect(status().isBadRequest());
        send("/api/auth/refresh", "{\"refreshToken\":\"invented\"}").andExpect(status().isUnauthorized());
    }

    private ResultActions refresh() throws Exception {
        return send("/api/auth/refresh", body());
    }

    private String body() {
        return "{\"refreshToken\":\"" + refreshToken + "\"}";
    }

    private ResultActions send(String path, String json) throws Exception {
        return mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static String read(ResultActions result, String path) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), path);
    }

    private int count(String sql) {
        return jdbc.queryForObject(sql, Integer.class);
    }
}
