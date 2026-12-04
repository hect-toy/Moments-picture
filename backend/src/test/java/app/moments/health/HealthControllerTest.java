package app.moments.health;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import app.moments.IntegrationTestBase;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class HealthControllerTest extends IntegrationTestBase {

    @Test
    void respondeOkCuandoBaseDeDatosYCarpetaEstanBien() throws Exception {
        mvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"))
                .andExpect(jsonPath("$.checks.database").value("ok"))
                .andExpect(jsonPath("$.checks.storage").value("ok"));
    }

    @Test
    void respondeDegradadoSiLaCarpetaDeFotosNoExiste() throws Exception {
        Path moved = PHOTOS.resolveSibling(PHOTOS.getFileName() + "-movida");
        Files.move(PHOTOS, moved);
        try {
            mvc.perform(get("/api/health"))
                    .andExpect(status().isServiceUnavailable())
                    .andExpect(jsonPath("$.status").value("degraded"))
                    .andExpect(jsonPath("$.checks.storage").value("error"));
        } finally {
            Files.move(moved, PHOTOS);
        }
    }
}
