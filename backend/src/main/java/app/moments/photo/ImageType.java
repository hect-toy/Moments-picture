package app.moments.photo;

import java.util.Optional;

/**
 * Tipos de imagen aceptados, detectados por los primeros bytes del archivo y no por su nombre o la
 * cabecera que manda el navegador, que se pueden falsificar.
 */
public enum ImageType {
    JPEG("image/jpeg", "jpg"),
    PNG("image/png", "png"),
    WEBP("image/webp", "webp"),
    HEIC("image/heic", "heic");

    public final String contentType;
    public final String extension;

    ImageType(String contentType, String extension) {
        this.contentType = contentType;
        this.extension = extension;
    }

    /** Hacen falta como mínimo 12 bytes del principio del archivo. */
    public static Optional<ImageType> detect(byte[] head) {
        if (head.length >= 3 && u(head[0]) == 0xFF && u(head[1]) == 0xD8 && u(head[2]) == 0xFF) return Optional.of(JPEG);
        if (head.length >= 8 && u(head[0]) == 0x89 && head[1] == 'P' && head[2] == 'N' && head[3] == 'G'
                && head[4] == 0x0D && head[5] == 0x0A && head[6] == 0x1A && head[7] == 0x0A) return Optional.of(PNG);
        if (head.length >= 12 && ascii(head, 0, "RIFF") && ascii(head, 8, "WEBP")) return Optional.of(WEBP);
        if (head.length >= 12 && ascii(head, 4, "ftyp")) {
            var brand = new String(head, 8, 4, java.nio.charset.StandardCharsets.US_ASCII);
            if (brand.matches("heic|heix|hevc|hevx|mif1|msf1|heim|heis")) return Optional.of(HEIC);
        }
        return Optional.empty();
    }

    private static int u(byte b) { return b & 0xFF; }

    private static boolean ascii(byte[] b, int offset, String s) {
        for (int i = 0; i < s.length(); i++) {
            if (b[offset + i] != s.charAt(i)) return false;
        }
        return true;
    }
}
