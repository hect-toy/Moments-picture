package app.moments.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class AdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final OrganizerRepository organizers;
    private final PasswordEncoder encoder;
    private final AdminProperties admin;

    public AdminBootstrap(OrganizerRepository organizers, PasswordEncoder encoder, AdminProperties admin) {
        this.organizers = organizers;
        this.encoder = encoder;
        this.admin = admin;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (organizers.count() > 0) return;
        if (!StringUtils.hasText(admin.email()) || !StringUtils.hasText(admin.password())) {
            log.warn("No hay organizadores. Define MOMENTS_ADMIN_EMAIL y MOMENTS_ADMIN_PASSWORD para crear el primero.");
            return;
        }
        if (admin.password().length() < 10) {
            throw new IllegalStateException("MOMENTS_ADMIN_PASSWORD debe tener al menos 10 caracteres");
        }
        String name = StringUtils.hasText(admin.name()) ? admin.name() : "Organizador";
        organizers.save(new Organizer(admin.email(), encoder.encode(admin.password()), name));
        log.info("Organizador inicial creado: {}", admin.email());
    }
}
