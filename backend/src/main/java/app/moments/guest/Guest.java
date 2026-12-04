package app.moments.guest;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "guests")
public class Guest {

    @Id
    private UUID id;

    @Column(name = "event_id", nullable = false)
    private UUID eventId;

    @Column(name = "display_name", nullable = false)
    private String displayName;

    @Column(name = "token_hash", nullable = false, unique = true)
    private String tokenHash;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Guest() {}

    public Guest(UUID eventId, String displayName, String tokenHash) {
        this.id = UUID.randomUUID();
        this.eventId = eventId;
        this.displayName = displayName;
        this.tokenHash = tokenHash;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getEventId() { return eventId; }
    public String getDisplayName() { return displayName; }
}
