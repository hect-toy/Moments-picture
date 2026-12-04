package app.moments.photo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import app.moments.FakeImageProcessor;
import app.moments.IntegrationTestBase;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

class PhotoPipelineTest extends IntegrationTestBase {

    @Autowired PhotoProcessingWorker worker;
    @Autowired PhotoRepository photos;

    void drainQueue() {
        for (int i = 0; i < 20 && worker.tick() > 0; i++) { }
    }

    PhotoStatus statusOf(String id) {
        return photos.findById(UUID.fromString(id)).orElseThrow().getStatus();
    }

    @Test
    void conModeracionPosteriorLaFotoProcesadaApareceEnLaGaleria() throws Exception {
        var admin = login(ADMIN_EMAIL, ADMIN_PASSWORD);
        String slug = JsonPath.read(createEvent(admin, "Galería abierta"), "$.slug");
        var token = joinAsGuest(slug, "Luisa");
        var id = upload(slug, token, JPEG);

        // Mientras se procesa no se ve ni se puede descargar.
        mvc.perform(get("/api/events/" + slug + "/gallery")).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/events/" + slug + "/photos/" + id + "/display.jpg")).andExpect(status().isNotFound());

        drainQueue();
        assertThat(statusOf(id)).isEqualTo(PhotoStatus.approved);

        mvc.perform(get("/api/events/" + slug + "/gallery"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(id))
                .andExpect(jsonPath("$[0].guestName").value("Luisa"))
                .andExpect(jsonPath("$[0].width").value(1600))
                .andExpect(jsonPath("$[0].thumbUrl").value("/api/events/" + slug + "/photos/" + id + "/thumb.jpg"));

        mvc.perform(get("/api/events/" + slug + "/photos/" + id + "/thumb.jpg"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("immutable")))
                .andExpect(content().bytes(FakeImageProcessor.THUMB));
        mvc.perform(get("/api/events/" + slug + "/photos/" + id + "/display.jpg"))
                .andExpect(content().bytes(FakeImageProcessor.DISPLAY));
        mvc.perform(get("/api/events/" + slug + "/photos/" + id + "/original.jpg")).andExpect(status().isNotFound());
    }

    @Test
    void conModeracionPreviaEsperaAprobacionYOcultarLaQuita() throws Exception {
        var admin = login(ADMIN_EMAIL, ADMIN_PASSWORD);
        var created = createEvent(admin, "Con filtro", "pre");
        String eventId = JsonPath.read(created, "$.id");
        String slug = JsonPath.read(created, "$.slug");
        var id = upload(slug, joinAsGuest(slug, "Mario"), JPEG);

        drainQueue();
        assertThat(statusOf(id)).isEqualTo(PhotoStatus.pending);
        mvc.perform(get("/api/events/" + slug + "/gallery")).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/events/" + slug + "/photos/" + id + "/thumb.jpg")).andExpect(status().isNotFound());

        // El organizador la ve en pendientes con sus propias URLs.
        mvc.perform(get("/api/admin/events/" + eventId + "/photos").param("status", "pending").session(admin))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].thumbUrl")
                        .value("/api/admin/events/" + eventId + "/photos/" + id + "/thumb.jpg"));
        mvc.perform(get("/api/admin/events/" + eventId + "/photos/" + id + "/thumb.jpg").session(admin))
                .andExpect(status().isOk());

        mvc.perform(post("/api/admin/events/" + eventId + "/photos/" + id + "/approve").session(admin))
                .andExpect(status().isOk());
        mvc.perform(get("/api/events/" + slug + "/gallery")).andExpect(jsonPath("$", hasSize(1)));

        mvc.perform(post("/api/admin/events/" + eventId + "/photos/" + id + "/hide").session(admin))
                .andExpect(status().isOk());
        assertThat(statusOf(id)).isEqualTo(PhotoStatus.hidden);
        mvc.perform(get("/api/events/" + slug + "/gallery")).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/events/" + slug + "/photos/" + id + "/display.jpg")).andExpect(status().isNotFound());
    }

    @Test
    void unaFotoQueNoSePuedeProcesarQuedaFallidaTrasTresIntentos() throws Exception {
        var admin = login(ADMIN_EMAIL, ADMIN_PASSWORD);
        String slug = JsonPath.read(createEvent(admin, "Con foto rota"), "$.slug");
        var broken = Arrays.copyOf(JPEG, JPEG.length + 4);
        System.arraycopy("ROTA".getBytes(StandardCharsets.US_ASCII), 0, broken, JPEG.length, 4);
        var id = upload(slug, joinAsGuest(slug, "Rosa"), broken);

        drainQueue();
        var photo = photos.findById(UUID.fromString(id)).orElseThrow();
        assertThat(photo.getStatus()).isEqualTo(PhotoStatus.failed);
        assertThat(photo.getAttempts()).isEqualTo(PhotoProcessingWorker.MAX_ATTEMPTS);
        assertThat(photo.getLastError()).contains("imagen dañada");
    }

    @Test
    void noSePuedeModerarUnaFotoQueSigueProcesandose() throws Exception {
        var admin = login(ADMIN_EMAIL, ADMIN_PASSWORD);
        var created = createEvent(admin, "Aún no");
        String eventId = JsonPath.read(created, "$.id");
        String slug = JsonPath.read(created, "$.slug");
        var id = upload(slug, joinAsGuest(slug, "Iván"), JPEG);
        mvc.perform(post("/api/admin/events/" + eventId + "/photos/" + id + "/approve").session(admin))
                .andExpect(status().isConflict());
    }

    @Test
    void laGaleriaSePaginaDeLaMasNuevaALaMasAntigua() throws Exception {
        var admin = login(ADMIN_EMAIL, ADMIN_PASSWORD);
        String slug = JsonPath.read(createEvent(admin, "Muchas fotos"), "$.slug");
        var token = joinAsGuest(slug, "Sofía");
        var ids = new String[5];
        for (int i = 0; i < ids.length; i++) ids[i] = upload(slug, token, JPEG);
        drainQueue();

        var first = mvc.perform(get("/api/events/" + slug + "/gallery").param("limit", "3"))
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].id").value(ids[4]))
                .andReturn().getResponse().getContentAsString();
        String lastTime = JsonPath.read(first, "$[2].createdAt");
        String lastId = JsonPath.read(first, "$[2].id");
        mvc.perform(get("/api/events/" + slug + "/gallery").param("limit", "3")
                        .param("beforeTime", lastTime).param("beforeId", lastId))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[1].id").value(ids[0]));
    }

    @Test
    void lasPantallasSeSuscribenAlEventoEnVivo() throws Exception {
        var admin = login(ADMIN_EMAIL, ADMIN_PASSWORD);
        var created = createEvent(admin, "En vivo");
        String slug = JsonPath.read(created, "$.slug");
        String eventId = JsonPath.read(created, "$.id");
        mvc.perform(get("/api/events/" + slug + "/stream").accept(MediaType.TEXT_EVENT_STREAM))
                .andExpect(request().asyncStarted());
        mvc.perform(get("/api/events/noexiste/stream").accept(MediaType.TEXT_EVENT_STREAM))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/admin/events/" + eventId + "/stream").accept(MediaType.TEXT_EVENT_STREAM))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/events/" + eventId + "/stream").session(admin).accept(MediaType.TEXT_EVENT_STREAM))
                .andExpect(request().asyncStarted());
    }
}
