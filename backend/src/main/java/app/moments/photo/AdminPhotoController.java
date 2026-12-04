package app.moments.photo;

import app.moments.auth.OrganizerPrincipal;
import app.moments.event.EventService;
import app.moments.live.LiveBroadcaster;
import app.moments.web.NotFoundException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/** Moderación: el organizador ve las fotos por estado, las aprueba u oculta, y recibe las nuevas en vivo. */
@RestController
@RequestMapping("/api/admin/events/{eventId}")
public class AdminPhotoController {

    private final EventService events;
    private final GalleryQueries gallery;
    private final PhotoRepository photos;
    private final PhotoFiles files;
    private final ModerationService moderation;
    private final LiveBroadcaster live;

    public AdminPhotoController(EventService events, GalleryQueries gallery, PhotoRepository photos, PhotoFiles files,
                                ModerationService moderation, LiveBroadcaster live) {
        this.events = events;
        this.gallery = gallery;
        this.photos = photos;
        this.files = files;
        this.moderation = moderation;
        this.live = live;
    }

    @GetMapping("/photos")
    public List<GalleryPhoto> list(@AuthenticationPrincipal OrganizerPrincipal me, @PathVariable UUID eventId,
                                   @RequestParam(defaultValue = "approved") PhotoStatus status,
                                   @RequestParam(required = false) Instant beforeTime,
                                   @RequestParam(required = false) UUID beforeId,
                                   @RequestParam(defaultValue = "100") int limit) {
        var event = events.owned(me.id(), eventId);
        return gallery.page(event.getId(), event.getSlug(), status, beforeTime, beforeId, Math.clamp(limit, 1, 200))
                .stream().map(p -> withAdminUrls(eventId, p)).toList();
    }

    @PostMapping("/photos/{photoId}/approve")
    public GalleryPhoto approve(@AuthenticationPrincipal OrganizerPrincipal me, @PathVariable UUID eventId,
                                @PathVariable UUID photoId) {
        return withAdminUrls(eventId, moderation.approve(events.owned(me.id(), eventId), photoId));
    }

    @PostMapping("/photos/{photoId}/hide")
    public GalleryPhoto hide(@AuthenticationPrincipal OrganizerPrincipal me, @PathVariable UUID eventId,
                             @PathVariable UUID photoId) {
        return withAdminUrls(eventId, moderation.hide(events.owned(me.id(), eventId), photoId));
    }

    @GetMapping("/photos/{photoId}/{variant:display|thumb}.jpg")
    public ResponseEntity<FileSystemResource> file(@AuthenticationPrincipal OrganizerPrincipal me,
                                                   @PathVariable UUID eventId, @PathVariable UUID photoId,
                                                   @PathVariable String variant) {
        var event = events.owned(me.id(), eventId);
        var photo = photos.findById(photoId)
                .filter(p -> p.getEventId().equals(event.getId()))
                .orElseThrow(() -> new NotFoundException("Foto no encontrada"));
        return files.serve(photo, variant);
    }

    @GetMapping("/stream")
    public SseEmitter stream(@AuthenticationPrincipal OrganizerPrincipal me, @PathVariable UUID eventId) {
        var event = events.owned(me.id(), eventId);
        return live.subscribe(LiveBroadcaster.adminChannel(event.getId()));
    }

    static GalleryPhoto withAdminUrls(UUID eventId, GalleryPhoto p) {
        var base = "/api/admin/events/" + eventId + "/photos/" + p.id();
        return new GalleryPhoto(p.id(), p.guestName(), p.albumId(), p.challengeId(), p.width(), p.height(),
                p.createdAt(), base + "/thumb.jpg", base + "/display.jpg");
    }
}
