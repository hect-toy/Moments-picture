package app.moments.photo;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Component;

/**
 * Procesa con libvips (vipsthumbnail): gira la foto según su orientación EXIF, la reduce, la pasa a sRGB
 * y quita los metadatos (incluida la ubicación GPS). El original queda intacto en el NAS.
 */
@Component
public class VipsImageProcessor implements ImageProcessor {

    static final int DISPLAY_SIZE = 1920;
    static final int THUMB_SIZE = 480;
    private static final long TIMEOUT_SECONDS = 120;

    @Override
    public Result process(Path original, Path display, Path thumb) throws IOException, InterruptedException {
        Files.createDirectories(display.getParent());
        Files.createDirectories(thumb.getParent());
        thumbnail(original, display, DISPLAY_SIZE, 85);
        thumbnail(original, thumb, THUMB_SIZE, 80);
        int width = Integer.parseInt(run(List.of("vipsheader", "-f", "width", display.toString())).trim());
        int height = Integer.parseInt(run(List.of("vipsheader", "-f", "height", display.toString())).trim());
        return new Result(width, height);
    }

    private static void thumbnail(Path in, Path out, int size, int quality) throws IOException, InterruptedException {
        // "NxN>" = cabe en un cuadro de NxN y nunca se agranda.
        run(List.of("vipsthumbnail", in.toString(),
                "--size", size + "x" + size + ">",
                "--export-profile", "srgb",
                "-o", out.toAbsolutePath() + "[Q=" + quality + ",strip,optimize_coding]"));
    }

    private static String run(List<String> command) throws IOException, InterruptedException {
        var process = new ProcessBuilder(command).redirectErrorStream(true).start();
        if (!process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            throw new IOException("libvips tardó demasiado: " + command.getFirst());
        }
        var output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        if (process.exitValue() != 0) {
            throw new IOException(command.getFirst() + " falló: " + output.strip());
        }
        return output;
    }
}
