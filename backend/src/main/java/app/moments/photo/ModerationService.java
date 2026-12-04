package app.moments.photo;

import app.moments.event.Event;
import app.moments.live.LiveBroadcaster;
import app.moments.web.ApiException;
import app.moments.web.NotFoundException;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class ModerationService {

    private final PhotoRepository photos;
    private final GalleryQueries gallery;
    private final LiveBroadcaster live;
    private final TransactionTemplate tx;

    public ModerationService(PhotoRepository photos, GalleryQueries gallery, LiveBroadcaster live, TransactionTemplate tx) {
        this.photos = photos;
        this.gallery = gallery;
        this.live = live;
        this.tx = tx;
    }

    public GalleryPhoto approve(Event event, UUID photoId) {
        tx.executeWithoutResult(s -> change(event, photoId).approve());
        var view = gallery.one(photoId, event.getSlug());
        live.publish(LiveBroadcaster.eventChannel(event.getSlug()), "photo.approved", view);
        live.publish(LiveBroadcaster.adminChannel(event.getId()), "photo.approved", view);
        return view;
    }

    /** Ocultar quita la foto de la galería y de todas las pantallas al instante. El archivo se conserva. */
    public GalleryPhoto hide(Event event, UUID photoId) {
        tx.executeWithoutResult(s -> change(event, photoId).hide());
        live.publish(LiveBroadcaster.eventChannel(event.getSlug()), "photo.hidden", Map.of("id", photoId));
        live.publish(LiveBroadcaster.adminChannel(event.getId()), "photo.hidden", Map.of("id", photoId));
        return gallery.one(photoId, event.getSlug());
    }

    private Photo change(Event event, UUID photoId) {
        var photo = photos.findById(photoId)
                .filter(p -> p.getEventId().equals(event.getId()))
                .orElseThrow(() -> new NotFoundException("Foto no encontrada"));
        if (photo.getDisplayPath() == null) {
            throw new ApiException(HttpStatus.CONFLICT, "La foto todavía se está procesando");
        }
        return photo;
    }
}
