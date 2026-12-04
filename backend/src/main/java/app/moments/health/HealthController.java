package app.moments.health;

import app.moments.config.StorageProperties;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Comprueba que la base de datos responde y que la carpeta de fotos permite escritura. */
@RestController
public class HealthController {

    public enum Check { ok, error }

    public record HealthResponse(String status, Map<String, Check> checks) {}

    private final JdbcTemplate jdbc;
    private final StorageProperties storage;

    public HealthController(JdbcTemplate jdbc, StorageProperties storage) {
        this.jdbc = jdbc;
        this.storage = storage;
    }

    @GetMapping("/api/health")
    public ResponseEntity<HealthResponse> health() {
        Map<String, Check> checks = new LinkedHashMap<>();
        checks.put("database", database());
        checks.put("storage", storage());
        boolean healthy = checks.values().stream().allMatch(c -> c == Check.ok);
        return ResponseEntity
                .status(healthy ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE)
                .body(new HealthResponse(healthy ? "ok" : "degraded", checks));
    }

    private Check database() {
        try {
            jdbc.queryForObject("select 1", Integer.class);
            return Check.ok;
        } catch (RuntimeException e) {
            return Check.error;
        }
    }

    private Check storage() {
        var dir = storage.photosDir();
        return Files.isDirectory(dir) && Files.isWritable(dir) ? Check.ok : Check.error;
    }
}
