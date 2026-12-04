package app.moments.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import app.moments.IntegrationTestBase;
import app.moments.auth.Organizer;
import app.moments.auth.OrganizerRepository;
import com.jayway.jsonpath.JsonPath;
import java.nio.file.Files;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;

class EventFlowTest extends IntegrationTestBase {

    static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0x10, 'J', 'F', 'I', 'F', 0, 1, 1, 0};

    @Autowired OrganizerRepository organizers;
    @Autowired PasswordEncoder encoder;

    MockHttpSession login(String email, String password) throws Exception {
        var result = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    String createEvent(MockHttpSession session, String name) throws Exception {
        var json = mvc.perform(post("/api/admin/events").session(session).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\",\"moderation\":\"post\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json;
    }

    String joinAsGuest(String slug, String name) throws Exception {
        var json = mvc.perform(post("/api/events/" + slug + "/guests").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"" + name + "\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.token");
    }

    @Test
    void organizadorCreaEventoEInvitadoSubeFoto() throws Exception {
        var session = login(ADMIN_EMAIL, ADMIN_PASSWORD);
        var created = createEvent(session, "Boda de Ana y Luis");
        String id = JsonPath.read(created, "$.id");
        String slug = JsonPath.read(created, "$.slug");
        assertThat(slug).matches("[a-z2-9]{8}");
        assertThat((String) JsonPath.read(created, "$.guestUrl")).isEqualTo("https://fotos.ejemplo.com/e/" + slug);

        var album = mvc.perform(post("/api/admin/events/" + id + "/albums").session(session)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Pista de baile\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String albumId = JsonPath.read(album, "$.id");
        var challenge = mvc.perform(post("/api/admin/events/" + id + "/challenges").session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Selfie con los novios\",\"description\":\"\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String challengeId = JsonPath.read(challenge, "$.id");

        mvc.perform(get("/api/events/" + slug))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Boda de Ana y Luis"))
                .andExpect(jsonPath("$.albums", hasSize(1)))
                .andExpect(jsonPath("$.challenges[0].title").value("Selfie con los novios"))
                .andExpect(jsonPath("$.organizerId").doesNotExist());

        var token = joinAsGuest(slug, "Tía Carmen");
        mvc.perform(multipart("/api/events/" + slug + "/photos")
                        .file(new MockMultipartFile("file", "IMG_0001.jpg", "image/jpeg", JPEG))
                        .param("albumId", albumId).param("challengeId", challengeId)
                        .header("X-Guest-Token", token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("processing"))
                .andExpect(jsonPath("$.albumId").value(albumId));

        mvc.perform(get("/api/events/" + slug + "/photos/mine").header("X-Guest-Token", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        try (var files = Files.list(PHOTOS.resolve(slug).resolve("originals"))) {
            var saved = files.toList();
            assertThat(saved).hasSize(1);
            assertThat(saved.getFirst().getFileName().toString()).endsWith(".jpg");
            assertThat(Files.readAllBytes(saved.getFirst())).isEqualTo(JPEG);
        }

        mvc.perform(get("/api/admin/events/" + id).session(session))
                .andExpect(jsonPath("$.guestCount").value(1))
                .andExpect(jsonPath("$.photoCount").value(1));

        // Un reto desactivado ya no se ofrece ni acepta fotos.
        mvc.perform(patch("/api/admin/events/" + id + "/challenges/" + challengeId).session(session)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/events/" + slug)).andExpect(jsonPath("$.challenges", hasSize(0)));
        mvc.perform(multipart("/api/events/" + slug + "/photos")
                        .file(new MockMultipartFile("file", "b.jpg", "image/jpeg", JPEG))
                        .param("challengeId", challengeId).header("X-Guest-Token", token))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rechazaArchivosQueNoSonFotosAunqueDiganSerlo() throws Exception {
        var session = login(ADMIN_EMAIL, ADMIN_PASSWORD);
        String slug = JsonPath.read(createEvent(session, "Fiesta"), "$.slug");
        var token = joinAsGuest(slug, "Pepe");
        mvc.perform(multipart("/api/events/" + slug + "/photos")
                        .file(new MockMultipartFile("file", "virus.jpg", "image/jpeg", "MZ esto no es una foto".getBytes()))
                        .header("X-Guest-Token", token))
                .andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void sinTokenOTokenDeOtroEventoNoSePuedeSubir() throws Exception {
        var session = login(ADMIN_EMAIL, ADMIN_PASSWORD);
        String slugA = JsonPath.read(createEvent(session, "Evento A"), "$.slug");
        String slugB = JsonPath.read(createEvent(session, "Evento B"), "$.slug");
        var tokenA = joinAsGuest(slugA, "Invitado A");
        var foto = new MockMultipartFile("file", "a.jpg", "image/jpeg", JPEG);

        mvc.perform(multipart("/api/events/" + slugB + "/photos").file(foto))
                .andExpect(status().isUnauthorized());
        mvc.perform(multipart("/api/events/" + slugB + "/photos").file(foto).header("X-Guest-Token", tokenA))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void elPanelRequiereSesionYNoMuestraEventosDeOtrosOrganizadores() throws Exception {
        mvc.perform(get("/api/admin/events")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + ADMIN_EMAIL + "\",\"password\":\"incorrecta\"}"))
                .andExpect(status().isUnauthorized());

        var admin = login(ADMIN_EMAIL, ADMIN_PASSWORD);
        String id = JsonPath.read(createEvent(admin, "Privado"), "$.id");

        organizers.save(new Organizer("otra@moments.test", encoder.encode("otra-contrasena-1"), "Otra"));
        var other = login("otra@moments.test", "otra-contrasena-1");
        mvc.perform(get("/api/admin/events/" + id).session(other)).andExpect(status().isNotFound());
        mvc.perform(get("/api/admin/events/" + id + "/qr.svg").session(other)).andExpect(status().isNotFound());
    }

    @Test
    void generaElQrDelEnlaceDeInvitados() throws Exception {
        var session = login(ADMIN_EMAIL, ADMIN_PASSWORD);
        String id = JsonPath.read(createEvent(session, "Con QR"), "$.id");
        mvc.perform(get("/api/admin/events/" + id + "/qr.svg").session(session))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("image/svg+xml"))
                .andExpect(content().string(containsString("<svg")));
    }

    @Test
    void eventoInexistenteDa404() throws Exception {
        mvc.perform(get("/api/events/noexiste")).andExpect(status().isNotFound());
    }
}
