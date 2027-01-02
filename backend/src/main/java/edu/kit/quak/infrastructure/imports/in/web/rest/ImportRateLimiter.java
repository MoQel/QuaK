package edu.kit.quak.infrastructure.imports.in.web.rest;

import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Fixed-window limit on how many imports one client may create per minute. A limit of 0 disables it. */
public class ImportRateLimiter {

    public static final Duration WINDOW = Duration.ofMinutes(1);
    private static final int MAX_TRACKED_CLIENTS = 10_000;

    private final int limit;
    private final Clock clock;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    public ImportRateLimiter(int limit, Clock clock) {
        this.limit = limit;
        this.clock = clock;
    }

    public boolean tryAcquire(String client) {
        if (limit <= 0) {
            return true;
        }
        long now = clock.millis();
        if (windows.size() >= MAX_TRACKED_CLIENTS && !windows.containsKey(client)) {
            makeRoom(now);
        }
        Window window = windows.compute(client, (key, current) ->
            current == null || current.isOver(now) ? new Window(now, 1) : new Window(current.start(), current.count() + 1)
        );
        return window.count() <= limit;
    }

    private void makeRoom(long now) {
        windows.values().removeIf(window -> window.isOver(now));
        if (windows.size() >= MAX_TRACKED_CLIENTS) {
            windows.clear();
        }
    }

    private record Window(long start, int count) {
        boolean isOver(long now) {
            return now - start >= WINDOW.toMillis();
        }
    }
}
