package com.nebras.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class LoginAttemptServiceTest {

    private static final class MutableClock extends Clock {
        Instant now = Instant.parse("2026-12-02T10:00:00Z");
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }

    private final MutableClock clock = new MutableClock();
    private final LoginAttemptService service = new LoginAttemptService(clock);
    private final String key = LoginAttemptService.key(" A@x.com ", "1.1.1.1");

    private void fail(int times) {
        for (int i = 0; i < times; i++) service.recordFailure(key);
    }

    @Test
    void keyNormalisesTheEmail() {
        assertThat(key).isEqualTo("a@x.com|1.1.1.1");
    }

    @Test
    void blocksOnlyAfterFiveFailures() {
        fail(4);
        assertThat(service.isBlocked(key)).isFalse();
        fail(1);
        assertThat(service.isBlocked(key)).isTrue();
    }

    @Test
    void doesNotBlockOtherEmailsOrAddresses() {
        fail(5);
        assertThat(service.isBlocked(LoginAttemptService.key("a@x.com", "2.2.2.2"))).isFalse();
        assertThat(service.isBlocked(LoginAttemptService.key("b@x.com", "1.1.1.1"))).isFalse();
    }

    @Test
    void unblocksAfterFifteenMinutes() {
        fail(5);
        clock.now = clock.now.plus(Duration.ofMinutes(14));
        assertThat(service.isBlocked(key)).isTrue();
        clock.now = clock.now.plus(Duration.ofMinutes(1));
        assertThat(service.isBlocked(key)).isFalse();
    }

    @Test
    void countRestartsAfterTheWindowExpires() {
        fail(5);
        clock.now = clock.now.plus(Duration.ofMinutes(15));
        fail(1);
        assertThat(service.isBlocked(key)).isFalse();
    }

    @Test
    void successClearsTheCounter() {
        fail(5);
        service.recordSuccess(key);
        assertThat(service.isBlocked(key)).isFalse();
    }
}
