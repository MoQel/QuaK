package edu.kit.quak.infrastructure.imports.in.web.rest;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.kit.quak.shared.tags.UnitTest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

@UnitTest
class ImportRateLimiterTest {

    private static final Instant START = Instant.parse("2026-11-18T12:00:00Z");

    private static final class MutableClock extends Clock {

        private Instant now = START;

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    @Test
    void allowsUpToLimitPerClient() {
        ImportRateLimiter limiter = new ImportRateLimiter(2, new MutableClock());

        assertTrue(limiter.tryAcquire("a"));
        assertTrue(limiter.tryAcquire("a"));
        assertFalse(limiter.tryAcquire("a"));
        assertTrue(limiter.tryAcquire("b"));
    }

    @Test
    void resetsAfterWindow() {
        MutableClock clock = new MutableClock();
        ImportRateLimiter limiter = new ImportRateLimiter(1, clock);

        assertTrue(limiter.tryAcquire("a"));
        assertFalse(limiter.tryAcquire("a"));
        clock.now = START.plus(ImportRateLimiter.WINDOW).plus(Duration.ofMillis(1));
        assertTrue(limiter.tryAcquire("a"));
    }

    @Test
    void forgetsClientsWhenTooManyAreTracked() {
        ImportRateLimiter limiter = new ImportRateLimiter(1, Clock.systemUTC());
        limiter.tryAcquire("first");

        for (int client = 0; client < 10_000; client++) {
            limiter.tryAcquire("client-" + client);
        }

        assertTrue(limiter.tryAcquire("first"));
    }

    @Test
    void zeroDisablesLimit() {
        ImportRateLimiter limiter = new ImportRateLimiter(0, new MutableClock());

        for (int i = 0; i < 100; i++) {
            assertTrue(limiter.tryAcquire("a"));
        }
    }
}
