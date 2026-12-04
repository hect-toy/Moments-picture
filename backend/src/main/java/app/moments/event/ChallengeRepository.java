package app.moments.event;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChallengeRepository extends JpaRepository<Challenge, UUID> {
    List<Challenge> findByEventIdOrderByPosition(UUID eventId);
    int countByEventId(UUID eventId);
}
