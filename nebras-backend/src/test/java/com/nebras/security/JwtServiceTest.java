package com.nebras.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

class JwtServiceTest {
    private static final String SECRET_A = "secret-a-secret-a-secret-a-secret-a-1234";
    private static final String SECRET_B = "secret-b-secret-b-secret-b-secret-b-5678";

    @Test
    void tokenRoundTripKeepsIdAndRole() {
        JwtService jwt = new JwtService(SECRET_A, 1);
        AuthUser user = jwt.parse(jwt.create(5, "TEACHER"));
        assertThat(user.id()).isEqualTo(5);
        assertThat(user.role()).isEqualTo("TEACHER");
    }

    @Test
    void shortSecretIsRejectedAtStartup() {
        assertThatThrownBy(() -> new JwtService("too-short", 1)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        String foreign = new JwtService(SECRET_B, 1).create(1, "ADMIN");
        assertThatThrownBy(() -> new JwtService(SECRET_A, 1).parse(foreign)).isInstanceOf(JwtException.class);
    }

    @Test
    void expiredTokenIsRejected() {
        JwtService jwt = new JwtService(SECRET_A, -1);
        String expired = jwt.create(1, "ADMIN");
        assertThatThrownBy(() -> jwt.parse(expired)).isInstanceOf(JwtException.class);
    }

    @Test
    void malformedTokenIsRejected() {
        assertThatThrownBy(() -> new JwtService(SECRET_A, 1).parse("abc.def.ghi")).isInstanceOf(JwtException.class);
    }
}
