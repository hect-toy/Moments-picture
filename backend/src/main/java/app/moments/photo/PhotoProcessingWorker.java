package app.moments.photo;

import app.moments.event.EventRepository;
import app.moments.event.Moderation;
import app.moments.live.LiveBroadcaster;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Cola de procesado sobre PostgreSQL: cada segundo toma fotos en estado 'processing' (con SKIP LOCKED, así
 * varias instancias no toman la misma), genera sus versiones y las publica. Si algo falla se reintenta
 * hasta {@value #MAX_ATTEMPTS} veces; si el servidor se reinicia a mitad, la foto sigue en la cola.
 */
@Component
public class PhotoProcessingWorker {

    private static final Logger log = LoggerFactory.getLogger(PhotoProcessingWorker.class);
    static final int MAX_ATTEMPTS = 3;
    static final int PARALLEL = 2;

    private final JdbcTemplate jdbc;
    private final TransactionTemplate tx;
    private final PhotoRepository photos;
    private final EventRepository events;
    private final PhotoStorage storage;
    private final ImageProcessor processor;
    private final GalleryQueries gallery;
    private final LiveBroadcaster live;
    private final ExecutorService pool = Executors.newFixedThreadPool(PARALLEL);
    private final boolean scheduled;

    public PhotoProcessingWorker(JdbcTemplate jdbc, TransactionTemplate tx, PhotoRepository photos, EventRepository events,
                                 PhotoStorage storage, ImageProcessor processor, GalleryQueries gallery, LiveBroadcaster live,
                                 @Value("${moments.worker.scheduled:true}") boolean scheduled) {
        this.scheduled = scheduled;
        this.jdbc = jdbc;
        this.tx = tx;
        this.photos = photos;
        this.events = events;
        this.storage = storage;
        this.processor = processor;
        this.gallery = gallery;
        this.live = live;
    }

    @Scheduled(fixedDelay = 1000)
    void scheduledTick() {
        if (scheduled) tick();
    }

    /** Procesa un lote. Devuelve cuántas fotos tomó (las pruebas lo llaman directamente). */
    public int tick() {
        List<UUID> claimed = claim(PARALLEL * 2);
        if (claimed.isEmpty()) return 0;
        List<Future<?>> running = claimed.stream().map(id -> pool.submit(() -> processOne(id))).<Future<?>>map(f -> f).toList();
        for (var f : running) {
            try {
                f.get();
            } catch (Exception e) {
                log.error("Error inesperado procesando fotos", e);
            }
        }
        return claimed.size();
    }

    @jakarta.annotation.PreDestroy
    void shutdown() {
        pool.shutdownNow();
    }

    /** Marca un intento en las fotos que toma, para que un fallo que tumba el proceso no se repita sin fin. */
    List<UUID> claim(int limit) {
        return tx.execute(status -> jdbc.queryForList("""
                update photos set attempts = attempts + 1
                where id in (
                    select id from photos
                    where status = 'processing' and attempts < ?
                    order by created_at
                    limit ?
                    for update skip locked)
                returning id
                """, UUID.class, MAX_ATTEMPTS, limit));
    }

    void processOne(UUID photoId) {
        var photo = photos.findById(photoId).orElse(null);
        if (photo == null || photo.getStatus() != PhotoStatus.processing) return;
        var event = events.findById(photo.getEventId()).orElseThrow();
        var displayRel = PhotoStorage.displayPath(event.getSlug(), photoId);
        var thumbRel = PhotoStorage.thumbPath(event.getSlug(), photoId);
        try {
            var result = processor.process(storage.resolve(photo.getOriginalPath()),
                    storage.resolve(displayRel), storage.resolve(thumbRel));
            boolean needsApproval = event.getModeration() == Moderation.pre;
            tx.executeWithoutResult(s -> photos.findById(photoId).ifPresent(p ->
                    p.markProcessed(displayRel, thumbRel, result.width(), result.height(), needsApproval)));
            var view = gallery.one(photoId, event.getSlug());
            if (needsApproval) {
                live.publish(LiveBroadcaster.adminChannel(event.getId()), "photo.pending", view);
            } else {
                live.publish(LiveBroadcaster.eventChannel(event.getSlug()), "photo.approved", view);
                live.publish(LiveBroadcaster.adminChannel(event.getId()), "photo.approved", view);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            var message = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            log.warn("No se pudo procesar la foto {} (intento {}): {}", photoId, photo.getAttempts(), message);
            tx.executeWithoutResult(s -> photos.findById(photoId).ifPresent(p -> {
                if (p.getAttempts() >= MAX_ATTEMPTS) p.markFailed(message);
                else p.recordError(message);
            }));
        }
    }
}
