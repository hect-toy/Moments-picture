package app.moments.auth;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class OrganizerDetailsService implements UserDetailsService {

    private final OrganizerRepository organizers;

    public OrganizerDetailsService(OrganizerRepository organizers) {
        this.organizers = organizers;
    }

    @Override
    public UserDetails loadUserByUsername(String email) {
        return organizers.findByEmail(email.toLowerCase())
                .map(OrganizerPrincipal::of)
                .orElseThrow(() -> new UsernameNotFoundException("No existe"));
    }
}
