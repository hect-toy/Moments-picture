package app.moments;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

/** Arranca la app completa contra PostgreSQL real y una carpeta temporal que hace de NAS. */
@SpringBootTest(properties = {
        "moments.admin.email=" + IntegrationTestBase.ADMIN_EMAIL,
        "moments.admin.password=" + IntegrationTestBase.ADMIN_PASSWORD,
        "moments.public-url=https://fotos.ejemplo.com",
        "moments.worker.scheduled=false"
})
@AutoConfigureMockMvc
@Import({TestcontainersConfig.class, FakeImageProcessor.class})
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

    public static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0x10, 'J', 'F', 'I', 'F', 0, 1, 1, 0};

    protected MockHttpSession login(String email, String password) throws Exception {
        var result = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    protected String createEvent(MockHttpSession session, String name) throws Exception {
        return createEvent(session, name, "post");
    }

    protected String createEvent(MockHttpSession session, String name, String moderation) throws Exception {
        return mvc.perform(post("/api/admin/events").session(session).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\",\"moderation\":\"" + moderation + "\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
    }

    protected String joinAsGuest(String slug, String name) throws Exception {
        var json = mvc.perform(post("/api/events/" + slug + "/guests").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"" + name + "\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.token");
    }

    /** Sube una foto y devuelve su id. */
    protected String upload(String slug, String token, byte[] bytes) throws Exception {
        var json = mvc.perform(multipart("/api/events/" + slug + "/photos")
                        .file(new MockMultipartFile("file", "foto.jpg", "image/jpeg", bytes))
                        .header("X-Guest-Token", token))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.id");
    }
}
