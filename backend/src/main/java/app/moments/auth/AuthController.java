package app.moments.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {}

    public record Me(UUID id, String email, String name) {}

    private final AuthenticationManager authManager;
    private final SecurityContextRepository contexts;

    public AuthController(AuthenticationManager authManager, SecurityContextRepository contexts) {
        this.authManager = authManager;
        this.contexts = contexts;
    }

    @PostMapping("/login")
    public ResponseEntity<Me> login(@Valid @RequestBody LoginRequest body, HttpServletRequest req, HttpServletResponse res) {
        try {
            var auth = authManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(body.email().toLowerCase(), body.password()));
            // Sesión nueva tras iniciar sesión, para que nadie pueda reutilizar una anterior (fijación de sesión).
            var old = req.getSession(false);
            if (old != null) old.invalidate();
            req.getSession(true);
            var context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(auth);
            SecurityContextHolder.setContext(context);
            contexts.saveContext(context, req, res);
            var p = (OrganizerPrincipal) auth.getPrincipal();
            return ResponseEntity.ok(new Me(p.id(), p.email(), p.name()));
        } catch (AuthenticationException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest req) {
        var session = req.getSession(false);
        if (session != null) session.invalidate();
        SecurityContextHolder.clearContext();
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public ResponseEntity<Me> me(@AuthenticationPrincipal OrganizerPrincipal p) {
        if (p == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        return ResponseEntity.ok(new Me(p.id(), p.email(), p.name()));
    }
}
