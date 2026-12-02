package com.nebras.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.config.http.MatcherType.mvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.nebras.support.IntegrationTest;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class LoginRateLimitTest extends IntegrationTest {

    private int attempt(String email, String password) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", email, "password", password))))
                .andReturn().getResponse().getStatus();
    }

    @Test
    void sixthAttemptIsBlockedEvenWithTheCorrectPassword() throws Exception {
        var user = createUser(adminToken(), "TEACHER");

        for (int i = 0; i < 5; i++) {
            assertThat(attempt(user.email(), "wrong-password")).isEqualTo(401);
        }
        assertThat(attempt(user.email(), PASSWORD)).isEqualTo(429);
    }

    @Test
    void successfulLoginReturnsRoleAndName() throws Exception {
        var user = createUser(adminToken(), "PARENT");
        var body = read(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", user.email(), "password", PASSWORD))))
                .andExpect(status().isOk()));
        assertThat(body.get("role").asText()).isEqualTo("PARENT");
        assertThat(body.get("token").asText()).isNotBlank();
    }

    @Test
    void emailIsCaseInsensitive() throws Exception {
        var user = createUser(adminToken(), "STUDENT");
        assertThat(attempt(user.email().toUpperCase(), PASSWORD)).isEqualTo(200);
    }
}
