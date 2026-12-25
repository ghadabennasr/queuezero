package com.queuezero.backend.web;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.queuezero.backend.EmbeddedDatabaseConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;

/** Every failure must look like {"error":{"code":"...","message":"..."}}, because the app parses it. */
@SpringBootTest(properties = "queuezero.simulation.enabled=false")
@AutoConfigureMockMvc
@Import(EmbeddedDatabaseConfig.class)
class ApiErrorFormatTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void missingTokenIsUnauthorized() throws Exception {
        expectError(get("/api/auth/me"), 401, "UNAUTHORIZED");
    }

    @Test
    void invalidTokenIsUnauthorizedAndKeepsTheStandardHeader() throws Exception {
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer not-a-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", containsString("Bearer")))
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }

    @Test
    void normalUserCannotReachTheSimulatorAdmin() throws Exception {
        expectError(get("/api/simulator/anything").with(jwt()), 403, "FORBIDDEN");
    }

    @Test
    void unreadableJsonIsABadRequest() throws Exception {
        expectError(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{bad"),
                400, "BAD_REQUEST");
    }

    @Test
    void wrongParameterTypeIsABadRequest() throws Exception {
        expectError(get("/api/locations/abc"), 400, "BAD_REQUEST");
    }

    @Test
    void unknownAddressIsNotFound() throws Exception {
        expectError(get("/api/nope").with(jwt()), 404, "NOT_FOUND");
    }

    @Test
    void wrongMethodIsRejected() throws Exception {
        expectError(put("/api/categories").with(jwt()), 405, "METHOD_NOT_ALLOWED");
    }

    @Test
    void invalidFieldsAreListed() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nope\",\"fullName\":\"Test User\",\"password\":\"password1\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.error.message", containsString("email")))
                .andExpect(jsonPath("$.error.message", not(containsString("password"))));
    }

    @Test
    void missingLocationKeepsItsMessage() throws Exception {
        mvc.perform(get("/api/locations/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"))
                .andExpect(jsonPath("$.error.message").value("Location not found"));
    }

    private void expectError(RequestBuilder request, int status, String code) throws Exception {
        mvc.perform(request)
                .andExpect(status().is(status))
                .andExpect(jsonPath("$.error.code").value(code))
                .andExpect(jsonPath("$.error.message").isNotEmpty());
    }
}
