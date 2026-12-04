package app.moments.photo;

import java.time.Clock;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/** Límite de subidas por invitado en una ventana de un minuto, para frenar abusos o errores en bucle. */
@Component
public class UploadRateLimiter {

    static final int MAX_PER_MINUTE = 30;
    private static final long WINDOW_MS = 60_000;

    private final ConcurrentHashMap<UUID, Deque<Long>> hits = new ConcurrentHashMap<>();
    private final Clock clock;

    public UploadRateLimiter() {
        this(Clock.systemUTC());
    }

    UploadRateLimiter(Clock clock) {
        this.clock = clock;
    }

    public boolean tryAcquire(UUID guestId) {
        long now = clock.millis();
        var deque = hits.computeIfAbsent(guestId, k -> new ArrayDeque<>());
        synchronized (deque) {
            while (!deque.isEmpty() && now - deque.peekFirst() >= WINDOW_MS) deque.pollFirst();
            if (deque.size() >= MAX_PER_MINUTE) return false;
            deque.addLast(now);
            return true;
        }
    }
}
