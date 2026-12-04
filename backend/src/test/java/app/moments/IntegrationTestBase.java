package app.moments;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/** Arranca la app completa contra PostgreSQL real y una carpeta temporal que hace de NAS. */
@SpringBootTest(properties = {
        "moments.admin.email=" + IntegrationTestBase.ADMIN_EMAIL,
        "moments.admin.password=" + IntegrationTestBase.ADMIN_PASSWORD,
        "moments.public-url=https://fotos.ejemplo.com"
})
@AutoConfigureMockMvc
@Import(TestcontainersConfig.class)
public abstract class IntegrationTestBase {

    public static final String ADMIN_EMAIL = "admin@moments.test";
    public static final String ADMIN_PASSWORD = "contrasena-de-prueba";
    public static final Path PHOTOS;

    static {
        try {
            PHOTOS = Files.createTempDirectory("moments-photos");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @DynamicPropertySource
    static void photos(DynamicPropertyRegistry registry) {
        registry.add("moments.storage.photos-dir", PHOTOS::toString);
    }

    @Autowired
    protected MockMvc mvc;
}
