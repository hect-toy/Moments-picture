package app.moments.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Dirección pública de la web (la del túnel), usada para armar el enlace del QR. */
@Validated
@ConfigurationProperties(prefix = "moments")
public record PublicProperties(@NotBlank String publicUrl) {

    public String guestUrl(String slug) {
        return publicUrl.replaceAll("/+$", "") + "/e/" + slug;
    }
}
