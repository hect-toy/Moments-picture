package app.moments.photo;

import app.moments.event.AlbumRepository;
import app.moments.event.ChallengeRepository;
import app.moments.event.Event;
import app.moments.guest.Guest;
import app.moments.web.ApiException;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class PhotoService {

    public static final long MAX_BYTES = 30L * 1024 * 1024;

    public record PhotoView(UUID id, PhotoStatus status, UUID albumId, UUID challengeId, Instant createdAt) {
        static PhotoView of(Photo p) {
            return new PhotoView(p.getId(), p.getStatus(), p.getAlbumId(), p.getChallengeId(), p.getCreatedAt());
        }
    }

    private final PhotoRepository photos;
    private final AlbumRepository albums;
    private final ChallengeRepository challenges;
    private final PhotoStorage storage;
    private final UploadRateLimiter limiter;

    public PhotoService(PhotoRepository photos, AlbumRepository albums, ChallengeRepository challenges,
                        PhotoStorage storage, UploadRateLimiter limiter) {
        this.photos = photos;
        this.albums = albums;
        this.challenges = challenges;
        this.storage = storage;
        this.limiter = limiter;
    }

    @Transactional
    public PhotoView upload(Event event, Guest guest, MultipartFile file, UUID albumId, UUID challengeId) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "No llegó ninguna foto");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new ApiException(HttpStatus.CONTENT_TOO_LARGE, "La foto es demasiado grande (máximo 30 MB)");
        }
        if (!limiter.tryAcquire(guest.getId())) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Estás subiendo muy rápido; espera un minuto");
        }
        if (albumId != null && albums.findById(albumId).filter(a -> a.getEventId().equals(event.getId())).isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Ese álbum no es de este evento");
        }
        if (challengeId != null && challenges.findById(challengeId)
                .filter(c -> c.getEventId().equals(event.getId()) && c.isActive()).isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Ese reto no está activo en este evento");
        }

        var id = UUID.randomUUID();
        String path;
        ImageType type;
        try (InputStream raw = file.getInputStream(); var in = new BufferedInputStream(raw)) {
            in.mark(16);
            type = ImageType.detect(in.readNBytes(12))
                    .orElseThrow(() -> new ApiException(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                            "Solo se aceptan fotos JPEG, PNG, WebP o HEIC"));
            in.reset();
            path = storage.saveOriginal(event.getSlug(), id + "." + type.extension, in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }

        try {
            var photo = photos.save(new Photo(id, event.getId(), guest.getId(), albumId, challengeId,
                    type.contentType, file.getSize(), path));
            return PhotoView.of(photo);
        } catch (RuntimeException e) {
            storage.delete(path);
            throw e;
        }
    }

    @Transactional(readOnly = true)
    public List<PhotoView> mine(Guest guest) {
        return photos.findByGuestIdOrderByCreatedAtDesc(guest.getId()).stream().map(PhotoView::of).toList();
    }
}
