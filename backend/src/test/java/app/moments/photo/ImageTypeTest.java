package app.moments.photo;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class ImageTypeTest {

    static byte[] bytes(int... values) {
        var b = new byte[values.length];
        for (int i = 0; i < values.length; i++) b[i] = (byte) values[i];
        return b;
    }

    static byte[] withAscii(byte[] prefix, String ascii) {
        var tail = ascii.getBytes(StandardCharsets.US_ASCII);
        var out = new byte[prefix.length + tail.length];
        System.arraycopy(prefix, 0, out, 0, prefix.length);
        System.arraycopy(tail, 0, out, prefix.length, tail.length);
        return out;
    }

    @Test
    void detectaJpegPngWebpYHeic() {
        assertThat(ImageType.detect(bytes(0xFF, 0xD8, 0xFF, 0xE1, 0, 0, 0, 0, 0, 0, 0, 0))).contains(ImageType.JPEG);
        assertThat(ImageType.detect(bytes(0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0))).contains(ImageType.PNG);
        assertThat(ImageType.detect("RIFF\0\0\0\0WEBP".getBytes(StandardCharsets.US_ASCII))).contains(ImageType.WEBP);
        assertThat(ImageType.detect(withAscii(bytes(0, 0, 0, 0x18), "ftypheic"))).contains(ImageType.HEIC);
        assertThat(ImageType.detect(withAscii(bytes(0, 0, 0, 0x18), "ftypmif1"))).contains(ImageType.HEIC);
    }

    @Test
    void rechazaOtrosArchivos() {
        assertThat(ImageType.detect("%PDF-1.7 hola".getBytes(StandardCharsets.US_ASCII))).isEmpty();
        assertThat(ImageType.detect(withAscii(bytes(0, 0, 0, 0x18), "ftypisom"))).isEmpty(); // video MP4
        assertThat(ImageType.detect(new byte[0])).isEmpty();
    }
}
