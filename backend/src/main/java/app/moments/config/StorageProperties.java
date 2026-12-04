package app.moments.config;

import jakarta.validation.constraints.NotNull;
import java.nio.file.Path;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Dónde se guardan las fotos. En producción es la carpeta compartida del NAS montada en el contenedor.
 */
@Validated
@ConfigurationProperties(prefix = "moments.storage")
public record StorageProperties(@NotNull Path photosDir) {}
