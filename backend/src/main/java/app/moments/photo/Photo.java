package app.moments.photo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "photos")
public class Photo {

    @Id
    private UUID id;

    @Column(name = "event_id", nullable = false)
    private UUID eventId;

    @Column(name = "guest_id", nullable = false)
    private UUID guestId;

    @Column(name = "album_id")
    private UUID albumId;

    @Column(name = "challenge_id")
    private UUID challengeId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PhotoStatus status;

    @Column(name = "content_type", nullable = false)
    private String contentType;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    @Column(name = "original_path", nullable = false)
    private String originalPath;

    private Integer width;
    private Integer height;

    @Column(name = "taken_at")
    private Instant takenAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Photo() {}

    public Photo(UUID id, UUID eventId, UUID guestId, UUID albumId, UUID challengeId,
                 String contentType, long sizeBytes, String originalPath) {
        this.id = id;
        this.eventId = eventId;
        this.guestId = guestId;
        this.albumId = albumId;
        this.challengeId = challengeId;
        this.status = PhotoStatus.processing;
        this.contentType = contentType;
        this.sizeBytes = sizeBytes;
        this.originalPath = originalPath;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getEventId() { return eventId; }
    public UUID getGuestId() { return guestId; }
    public UUID getAlbumId() { return albumId; }
    public UUID getChallengeId() { return challengeId; }
    public PhotoStatus getStatus() { return status; }
    public String getContentType() { return contentType; }
    public long getSizeBytes() { return sizeBytes; }
    public String getOriginalPath() { return originalPath; }
    public Instant getCreatedAt() { return createdAt; }
}
