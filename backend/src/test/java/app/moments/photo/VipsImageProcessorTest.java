package app.moments.photo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Prueba real contra libvips. Se salta si vipsthumbnail no está instalado (en Docker y CI sí está). */
class VipsImageProcessorTest {

    static boolean vipsAvailable() {
        try {
            return new ProcessBuilder("vipsthumbnail", "--version").start().waitFor() == 0;
        } catch (Exception e) {
            return false;
        }
    }

    @Test
    void reduceLaFotoSinAgrandarla(@TempDir Path dir) throws Exception {
        assumeTrue(vipsAvailable(), "libvips no instalado");
        var original = dir.resolve("original.png");
        // Imagen de 3000x2000 generada con libvips.
        var p = new ProcessBuilder(List.of("vips", "black", original.toString(), "3000", "2000")).inheritIO().start();
        assertThat(p.waitFor()).isZero();

        var result = new VipsImageProcessor().process(original, dir.resolve("d/x.jpg"), dir.resolve("t/x.jpg"));

        assertThat(result.width()).isEqualTo(1920);
        assertThat(result.height()).isEqualTo(1280);
        assertThat(Files.readAllBytes(dir.resolve("t/x.jpg"))).startsWith((byte) 0xFF, (byte) 0xD8);
        assertThat(ImageType.detect(Files.readAllBytes(dir.resolve("d/x.jpg")))).contains(ImageType.JPEG);
    }
}
