package app.moments.event;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventRepository extends JpaRepository<Event, UUID> {
    Optional<Event> findBySlug(String slug);
    List<Event> findByOrganizerIdOrderByCreatedAtDesc(UUID organizerId);
    boolean existsBySlug(String slug);
}
