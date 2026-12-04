package app.moments.auth;

import java.util.List;
import java.util.UUID;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/** El organizador con sesión iniciada. */
public record OrganizerPrincipal(UUID id, String email, String name, String passwordHash) implements UserDetails {

    static OrganizerPrincipal of(Organizer o) {
        return new OrganizerPrincipal(o.getId(), o.getEmail(), o.getName(), o.getPasswordHash());
    }

    @Override public List<? extends GrantedAuthority> getAuthorities() { return List.of(new SimpleGrantedAuthority("ROLE_ORGANIZER")); }
    @Override public String getPassword() { return passwordHash; }
    @Override public String getUsername() { return email; }
}
