package app.moments.event;

import java.security.SecureRandom;
import org.springframework.stereotype.Component;

/**
 * Código corto del evento que va en el QR. Sin letras que se confunden (0/o, 1/l/i) y con
 * suficiente azar para que no se pueda adivinar: 31^8 ≈ 850 mil millones de combinaciones.
 */
@Component
public class SlugGenerator {

    private static final String ALPHABET = "abcdefghjkmnpqrstuvwxyz23456789";
    private static final int LENGTH = 8;
    private final SecureRandom random = new SecureRandom();

    public String next() {
        var sb = new StringBuilder(LENGTH);
        for (int i = 0; i < LENGTH; i++) {
            sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }
}
