package app.moments.live;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Avisos en vivo por Server-Sent Events: la galería y las pantallas abren una conexión y reciben cada foto
 * nueva u ocultada. Es solo de servidor a cliente, pasa sin problemas por Caddy y Cloudflare Tunnel, y el
 * navegador se reconecta solo si se corta.
 */
@Component
public class LiveBroadcaster {

    private static final Logger log = LoggerFactory.getLogger(LiveBroadcaster.class);
    static final Duration TIMEOUT = Duration.ofMinutes(30);

    private final Map<String, List<SseEmitter>> channels = new ConcurrentHashMap<>();

    public static String eventChannel(String slug) { return "event:" + slug; }
    public static String adminChannel(java.util.UUID eventId) { return "admin:" + eventId; }

    public SseEmitter subscribe(String channel) {
        var emitter = new SseEmitter(TIMEOUT.toMillis());
        var list = channels.computeIfAbsent(channel, k -> new CopyOnWriteArrayList<>());
        list.add(emitter);
        Runnable remove = () -> list.remove(emitter);
        emitter.onCompletion(remove);
        emitter.onTimeout(remove);
        emitter.onError(e -> remove.run());
        try {
            // Primer mensaje: confirma la conexión y le dice al navegador cada cuánto reintentar.
            emitter.send(SseEmitter.event().name("ready").reconnectTime(3000).data("ok"));
        } catch (IOException e) {
            remove.run();
        }
        return emitter;
    }

    public void publish(String channel, String eventName, Object data) {
        var list = channels.get(channel);
        if (list == null) return;
        for (var emitter : list) {
            try {
                emitter.send(SseEmitter.event().name(eventName).data(data));
            } catch (IOException | IllegalStateException e) {
                list.remove(emitter);
            }
        }
    }

    public int subscribers(String channel) {
        var list = channels.get(channel);
        return list == null ? 0 : list.size();
    }

    /** Mantiene viva la conexión: Cloudflare corta las que pasan 100 s sin datos. */
    @Scheduled(fixedRate = 20_000)
    void heartbeat() {
        channels.forEach((channel, list) -> {
            for (var emitter : list) {
                try {
                    emitter.send(SseEmitter.event().comment("ping"));
                } catch (IOException | IllegalStateException e) {
                    list.remove(emitter);
                }
            }
        });
        channels.values().removeIf(List::isEmpty);
        log.trace("heartbeat enviado");
    }
}
