package app.moments.photo;

import java.nio.file.Path;

/** Genera la versión para pantalla y la miniatura de una foto. */
public interface ImageProcessor {

    /** Ancho y alto de la versión para pantalla, ya girada según la orientación de la cámara. */
    record Result(int width, int height) {}

    Result process(Path original, Path display, Path thumb) throws Exception;
}
