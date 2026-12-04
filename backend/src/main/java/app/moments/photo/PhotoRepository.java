package app.moments.photo;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PhotoRepository extends JpaRepository<Photo, UUID> {
    long countByEventId(UUID eventId);
    List<Photo> findByGuestIdOrderByCreatedAtDesc(UUID guestId);
}
