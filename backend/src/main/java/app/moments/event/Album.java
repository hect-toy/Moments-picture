package app.moments.event;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "albums")
public class Album {

    @Id
    private UUID id;

    @Column(name = "event_id", nullable = false)
    private UUID eventId;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private int position;

    protected Album() {}

    public Album(UUID eventId, String name, int position) {
        this.id = UUID.randomUUID();
        this.eventId = eventId;
        this.name = name;
        this.position = position;
    }

    public UUID getId() { return id; }
    public UUID getEventId() { return eventId; }
    public String getName() { return name; }
    public int getPosition() { return position; }
}
