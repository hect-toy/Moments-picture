package app.moments.event;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AlbumRepository extends JpaRepository<Album, UUID> {
    List<Album> findByEventIdOrderByPosition(UUID eventId);
    int countByEventId(UUID eventId);
}
