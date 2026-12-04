package app.moments.photo;

import app.moments.config.StorageProperties;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import org.springframework.stereotype.Component;

/**
 * Guarda los archivos en la carpeta del NAS: {evento}/originals/{id}.{ext}.
 * Se escribe primero a un archivo temporal en la misma carpeta y luego se renombra, así nunca queda
 * una foto a medias con su nombre definitivo si se corta la conexión.
 */
@Component
public class PhotoStorage {

    private final Path root;

    public PhotoStorage(StorageProperties props) {
        this.root = props.photosDir();
    }

    /** Devuelve la ruta relativa a la carpeta de fotos, que es lo que se guarda en la base de datos. */
    public String saveOriginal(String eventSlug, String fileName, InputStream in) {
        var relative = Path.of(eventSlug, "originals", fileName);
        var target = root.resolve(relative);
        try {
            Files.createDirectories(target.getParent());
            var tmp = Files.createTempFile(target.getParent(), ".subiendo-", ".tmp");
            try {
                Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
                Files.move(tmp, target, StandardCopyOption.ATOMIC_MOVE);
            } finally {
                Files.deleteIfExists(tmp);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo guardar la foto en el NAS", e);
        }
        return relative.toString().replace('\\', '/');
    }

    public Path resolve(String relativePath) {
        var path = root.resolve(relativePath).normalize();
        if (!path.startsWith(root.normalize())) throw new IllegalArgumentException("Ruta fuera de la carpeta de fotos");
        return path;
    }

    public static String displayPath(String eventSlug, java.util.UUID photoId) {
        return eventSlug + "/display/" + photoId + ".jpg";
    }

    public static String thumbPath(String eventSlug, java.util.UUID photoId) {
        return eventSlug + "/thumbs/" + photoId + ".jpg";
    }

    public void delete(String relativePath) {
        try {
            Files.deleteIfExists(root.resolve(relativePath));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
