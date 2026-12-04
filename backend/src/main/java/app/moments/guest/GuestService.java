package app.moments.guest;

import app.moments.event.Event;
import app.moments.web.ApiException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Los invitados entran solo con su nombre. Reciben un token aleatorio que el navegador guarda y envía
 * en cada subida. En la base de datos se guarda solo su hash, así que una copia de la base no sirve para suplantarlos.
 */
@Service
public class GuestService {

    public record Joined(UUID guestId, String displayName, String token) {}

    private final GuestRepository guests;
    private final SecureRandom random = new SecureRandom();

    public GuestService(GuestRepository guests) {
        this.guests = guests;
    }

    @Transactional
    public Joined join(Event event, String displayName) {
        var bytes = new byte[32];
        random.nextBytes(bytes);
        var token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        var guest = guests.save(new Guest(event.getId(), displayName.trim(), hash(token)));
        return new Joined(guest.getId(), guest.getDisplayName(), token);
    }

    @Transactional(readOnly = true)
    public Guest authenticate(Event event, String token) {
        if (token == null || token.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Primero escribe tu nombre para entrar al evento");
        }
        return guests.findByTokenHash(hash(token))
                .filter(g -> g.getEventId().equals(event.getId()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Tu sesión no es válida para este evento"));
    }

    static String hash(String token) {
        try {
            var digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
