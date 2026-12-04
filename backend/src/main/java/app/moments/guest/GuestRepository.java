package app.moments.guest;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GuestRepository extends JpaRepository<Guest, UUID> {
    long countByEventId(UUID eventId);
    Optional<Guest> findByTokenHash(String tokenHash);
}
