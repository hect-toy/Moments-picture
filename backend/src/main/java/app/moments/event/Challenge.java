package app.moments.event;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "challenges")
public class Challenge {

    @Id
    private UUID id;

    @Column(name = "event_id", nullable = false)
    private UUID eventId;

    @Column(nullable = false)
    private String title;

    private String description;

    @Column(nullable = false)
    private boolean active;

    @Column(nullable = false)
    private int position;

    protected Challenge() {}

    public Challenge(UUID eventId, String title, String description, int position) {
        this.id = UUID.randomUUID();
        this.eventId = eventId;
        this.title = title;
        this.description = description;
        this.active = true;
        this.position = position;
    }

    public void setActive(boolean active) { this.active = active; }

    public UUID getId() { return id; }
    public UUID getEventId() { return eventId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public boolean isActive() { return active; }
    public int getPosition() { return position; }
}
