package app.moments;

import app.moments.photo.ImageProcessor;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Primary;

/** Sustituye a libvips en las pruebas: copia bytes fijos y falla si el original contiene "ROTA". */
@TestConfiguration
@Primary
public class FakeImageProcessor implements ImageProcessor {

    public static final byte[] DISPLAY = "display".getBytes(StandardCharsets.UTF_8);
    public static final byte[] THUMB = "thumb".getBytes(StandardCharsets.UTF_8);

    @Override
    public Result process(Path original, Path display, Path thumb) throws IOException {
        if (new String(Files.readAllBytes(original), StandardCharsets.ISO_8859_1).contains("ROTA")) {
            throw new IOException("imagen dañada");
        }
        Files.createDirectories(display.getParent());
        Files.createDirectories(thumb.getParent());
        Files.write(display, DISPLAY);
        Files.write(thumb, THUMB);
        return new Result(1600, 1200);
    }
}
