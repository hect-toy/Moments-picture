package app.moments.photo;

import app.moments.event.EventService;
import app.moments.live.LiveBroadcaster;
import app.moments.web.NotFoundException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/** Galería pública del evento: la ve cualquiera que tenga el enlace del QR. Solo fotos aprobadas. */
@RestController
@RequestMapping("/api/events/{slug}")
public class GalleryController {

    private final EventService events;
    private final GalleryQueries gallery;
    private final PhotoRepository photos;
    private final PhotoFiles files;
    private final LiveBroadcaster live;

    public GalleryController(EventService events, GalleryQueries gallery, PhotoRepository photos, PhotoFiles files,
                             LiveBroadcaster live) {
        this.events = events;
        this.gallery = gallery;
        this.photos = photos;
        this.files = files;
        this.live = live;
    }

    @GetMapping("/gallery")
    public List<GalleryPhoto> gallery(@PathVariable String slug,
                                      @RequestParam(required = false) Instant beforeTime,
                                      @RequestParam(required = false) UUID beforeId,
                                      @RequestParam(defaultValue = "60") int limit) {
        var event = events.bySlug(slug);
        return gallery.page(event.getId(), slug, PhotoStatus.approved, beforeTime, beforeId, Math.clamp(limit, 1, 200));
    }

    @GetMapping("/stream")
    public SseEmitter stream(@PathVariable String slug) {
        events.bySlug(slug);
        return live.subscribe(LiveBroadcaster.eventChannel(slug));
    }

    @GetMapping("/photos/{photoId}/{variant:display|thumb}.jpg")
    public ResponseEntity<FileSystemResource> file(@PathVariable String slug, @PathVariable UUID photoId,
                                                   @PathVariable String variant) {
        var event = events.bySlug(slug);
        var photo = photos.findById(photoId)
                .filter(p -> p.getEventId().equals(event.getId()) && p.getStatus() == PhotoStatus.approved)
                .orElseThrow(() -> new NotFoundException("Foto no encontrada"));
        return files.serve(photo, variant);
    }
}
