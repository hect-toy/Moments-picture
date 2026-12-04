package app.moments.photo;

import app.moments.web.NotFoundException;
import java.nio.file.Files;
import java.time.Duration;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

/** Entrega los JPEG procesados. Nunca cambian, así que el navegador y las pantallas los guardan en caché. */
@Component
public class PhotoFiles {

    private final PhotoStorage storage;

    public PhotoFiles(PhotoStorage storage) {
        this.storage = storage;
    }

    public ResponseEntity<FileSystemResource> serve(Photo photo, String variant) {
        var relative = "thumb".equals(variant) ? photo.getThumbPath() : photo.getDisplayPath();
        if (relative == null) throw new NotFoundException("Foto no disponible");
        var path = storage.resolve(relative);
        if (!Files.isRegularFile(path)) throw new NotFoundException("Foto no disponible");
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePrivate().immutable())
                .body(new FileSystemResource(path));
    }
}
