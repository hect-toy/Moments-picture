package app.moments.photo;

import java.time.Instant;
import java.util.UUID;

/** Una foto tal como la ven la galería y las pantallas. */
public record GalleryPhoto(
        UUID id,
        String guestName,
        UUID albumId,
        UUID challengeId,
        Integer width,
        Integer height,
        Instant createdAt,
        String thumbUrl,
        String displayUrl) {

    public static String fileUrl(String slug, UUID id, String variant) {
        return "/api/events/" + slug + "/photos/" + id + "/" + variant + ".jpg";
    }
}
