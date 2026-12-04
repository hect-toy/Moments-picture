package app.moments.photo;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class UploadRateLimiterTest {

    static class MovableClock extends Clock {
        Instant now = Instant.parse("2026-12-04T20:00:00Z");
        @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }

    @Test
    void limitaPorInvitadoYSeLiberaAlMinuto() {
        var clock = new MovableClock();
        var limiter = new UploadRateLimiter(clock);
        var guest = UUID.randomUUID();
        for (int i = 0; i < UploadRateLimiter.MAX_PER_MINUTE; i++) assertThat(limiter.tryAcquire(guest)).isTrue();
        assertThat(limiter.tryAcquire(guest)).isFalse();
        assertThat(limiter.tryAcquire(UUID.randomUUID())).as("otro invitado no se ve afectado").isTrue();

        clock.now = clock.now.plus(Duration.ofSeconds(61));
        assertThat(limiter.tryAcquire(guest)).isTrue();
    }
}
