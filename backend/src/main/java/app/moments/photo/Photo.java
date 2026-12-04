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

    @Column(name = "display_path")
    private String displayPath;

    @Column(name = "thumb_path")
    private String thumbPath;

    @Column(nullable = false)
    private int attempts;

    @Column(name = "processed_at")
    private Instant processedAt;

    @Column(name = "last_error")
    private String lastError;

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

    /** Versiones listas: según la moderación del evento queda visible o esperando aprobación. */
    public void markProcessed(String displayPath, String thumbPath, int width, int height, boolean needsApproval) {
        this.displayPath = displayPath;
        this.thumbPath = thumbPath;
        this.width = width;
        this.height = height;
        this.processedAt = Instant.now();
        this.lastError = null;
        this.status = needsApproval ? PhotoStatus.pending : PhotoStatus.approved;
    }

    public void markFailed(String error) {
        this.status = PhotoStatus.failed;
        this.lastError = error;
    }

    public void recordError(String error) {
        this.lastError = error;
    }

    public void approve() {
        requireProcessed();
        this.status = PhotoStatus.approved;
    }

    public void hide() {
        requireProcessed();
        this.status = PhotoStatus.hidden;
    }

    private void requireProcessed() {
        if (displayPath == null) throw new IllegalStateException("La foto todavía no está procesada");
    }

    public UUID getId() { return id; }
    public String getDisplayPath() { return displayPath; }
    public String getThumbPath() { return thumbPath; }
    public Integer getWidth() { return width; }
    public Integer getHeight() { return height; }
    public int getAttempts() { return attempts; }
    public String getLastError() { return lastError; }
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
