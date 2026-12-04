package app.moments.health;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import app.moments.TestcontainersConfig;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfig.class)
class HealthControllerTest {

    static final Path PHOTOS;

    static {
        try {
            PHOTOS = Files.createTempDirectory("moments-photos");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @DynamicPropertySource
    static void storage(DynamicPropertyRegistry registry) {
        registry.add("moments.storage.photos-dir", PHOTOS::toString);
    }

    @Autowired
    MockMvc mvc;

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
