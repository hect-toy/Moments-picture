package app.moments.event;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "events")
public class Event {

    @Id
    private UUID id;

    @Column(name = "organizer_id", nullable = false)
    private UUID organizerId;

    @Column(nullable = false, unique = true)
    private String slug;

    @Column(nullable = false)
    private String name;

    @Column(name = "starts_at")
    private Instant startsAt;

    @Column(name = "ends_at")
    private Instant endsAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Moderation moderation;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Event() {}

    public Event(UUID organizerId, String slug, String name, Instant startsAt, Instant endsAt, Moderation moderation) {
        this.id = UUID.randomUUID();
        this.organizerId = organizerId;
        this.slug = slug;
        this.createdAt = Instant.now();
        update(name, startsAt, endsAt, moderation);
    }

    public void update(String name, Instant startsAt, Instant endsAt, Moderation moderation) {
        this.name = name;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.moderation = moderation;
    }

    public UUID getId() { return id; }
    public UUID getOrganizerId() { return organizerId; }
    public String getSlug() { return slug; }
    public String getName() { return name; }
    public Instant getStartsAt() { return startsAt; }
    public Instant getEndsAt() { return endsAt; }
    public Moderation getModeration() { return moderation; }
    public Instant getCreatedAt() { return createdAt; }
}
