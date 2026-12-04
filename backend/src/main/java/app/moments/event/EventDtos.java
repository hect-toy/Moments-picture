package app.moments.event;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class EventDtos {

    private EventDtos() {}

    public record EventRequest(
            @NotBlank @Size(max = 120) String name,
            Instant startsAt,
            Instant endsAt,
            @NotNull Moderation moderation) {}

    public record AlbumRequest(@NotBlank @Size(max = 60) String name) {}

    public record ChallengeRequest(@NotBlank @Size(max = 80) String title, @Size(max = 300) String description) {}

    public record ChallengeUpdate(@NotNull Boolean active) {}

    public record AlbumView(UUID id, String name) {
        static AlbumView of(Album a) { return new AlbumView(a.getId(), a.getName()); }
    }

    public record ChallengeView(UUID id, String title, String description, boolean active) {
        static ChallengeView of(Challenge c) {
            return new ChallengeView(c.getId(), c.getTitle(), c.getDescription(), c.isActive());
        }
    }

    public record EventSummary(UUID id, String slug, String name, Instant startsAt, Instant endsAt, Moderation moderation) {
        static EventSummary of(Event e) {
            return new EventSummary(e.getId(), e.getSlug(), e.getName(), e.getStartsAt(), e.getEndsAt(), e.getModeration());
        }
    }

    public record EventDetail(
            UUID id, String slug, String name, Instant startsAt, Instant endsAt, Moderation moderation,
            String guestUrl, long guestCount, long photoCount,
            List<AlbumView> albums, List<ChallengeView> challenges) {}

    /** Lo que ve un invitado: sin datos internos del organizador. */
    public record PublicEvent(String slug, String name, List<AlbumView> albums, List<ChallengeView> challenges) {}
}
