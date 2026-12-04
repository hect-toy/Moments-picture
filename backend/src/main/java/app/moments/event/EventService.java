package app.moments.event;

import app.moments.config.PublicProperties;
import app.moments.event.EventDtos.AlbumRequest;
import app.moments.event.EventDtos.AlbumView;
import app.moments.event.EventDtos.ChallengeRequest;
import app.moments.event.EventDtos.ChallengeView;
import app.moments.event.EventDtos.EventDetail;
import app.moments.event.EventDtos.EventRequest;
import app.moments.event.EventDtos.EventSummary;
import app.moments.event.EventDtos.PublicEvent;
import app.moments.guest.GuestRepository;
import app.moments.photo.PhotoRepository;
import app.moments.web.ApiException;
import app.moments.web.NotFoundException;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class EventService {

    private final EventRepository events;
    private final AlbumRepository albums;
    private final ChallengeRepository challenges;
    private final GuestRepository guests;
    private final PhotoRepository photos;
    private final SlugGenerator slugs;
    private final PublicProperties publicProps;

    public EventService(EventRepository events, AlbumRepository albums, ChallengeRepository challenges,
                        GuestRepository guests, PhotoRepository photos, SlugGenerator slugs, PublicProperties publicProps) {
        this.events = events;
        this.albums = albums;
        this.challenges = challenges;
        this.guests = guests;
        this.photos = photos;
        this.slugs = slugs;
        this.publicProps = publicProps;
    }

    @Transactional(readOnly = true)
    public List<EventSummary> list(UUID organizerId) {
        return events.findByOrganizerIdOrderByCreatedAtDesc(organizerId).stream().map(EventSummary::of).toList();
    }

    public EventDetail create(UUID organizerId, EventRequest req) {
        validateDates(req);
        String slug;
        do {
            slug = slugs.next();
        } while (events.existsBySlug(slug));
        var event = events.save(new Event(organizerId, slug, req.name().trim(), req.startsAt(), req.endsAt(), req.moderation()));
        return detail(event);
    }

    @Transactional(readOnly = true)
    public EventDetail get(UUID organizerId, UUID eventId) {
        return detail(owned(organizerId, eventId));
    }

    public EventDetail update(UUID organizerId, UUID eventId, EventRequest req) {
        validateDates(req);
        var event = owned(organizerId, eventId);
        event.update(req.name().trim(), req.startsAt(), req.endsAt(), req.moderation());
        return detail(event);
    }

    public AlbumView addAlbum(UUID organizerId, UUID eventId, AlbumRequest req) {
        var event = owned(organizerId, eventId);
        int position = albums.countByEventId(event.getId());
        return AlbumView.of(albums.save(new Album(event.getId(), req.name().trim(), position)));
    }

    public ChallengeView addChallenge(UUID organizerId, UUID eventId, ChallengeRequest req) {
        var event = owned(organizerId, eventId);
        int position = challenges.countByEventId(event.getId());
        var description = req.description() == null || req.description().isBlank() ? null : req.description().trim();
        return ChallengeView.of(challenges.save(new Challenge(event.getId(), req.title().trim(), description, position)));
    }

    public ChallengeView setChallengeActive(UUID organizerId, UUID eventId, UUID challengeId, boolean active) {
        var event = owned(organizerId, eventId);
        var challenge = challenges.findById(challengeId)
                .filter(c -> c.getEventId().equals(event.getId()))
                .orElseThrow(() -> new NotFoundException("Reto no encontrado"));
        challenge.setActive(active);
        return ChallengeView.of(challenge);
    }

    @Transactional(readOnly = true)
    public PublicEvent publicEvent(String slug) {
        var event = bySlug(slug);
        return new PublicEvent(
                event.getSlug(),
                event.getName(),
                albums.findByEventIdOrderByPosition(event.getId()).stream().map(AlbumView::of).toList(),
                challenges.findByEventIdOrderByPosition(event.getId()).stream()
                        .filter(Challenge::isActive).map(ChallengeView::of).toList());
    }

    @Transactional(readOnly = true)
    public Event bySlug(String slug) {
        return events.findBySlug(slug).orElseThrow(() -> new NotFoundException("Evento no encontrado"));
    }

    @Transactional(readOnly = true)
    public Event owned(UUID organizerId, UUID eventId) {
        // Un evento de otro organizador se trata como inexistente para no revelar que existe.
        return events.findById(eventId)
                .filter(e -> e.getOrganizerId().equals(organizerId))
                .orElseThrow(() -> new NotFoundException("Evento no encontrado"));
    }

    private EventDetail detail(Event e) {
        return new EventDetail(
                e.getId(), e.getSlug(), e.getName(), e.getStartsAt(), e.getEndsAt(), e.getModeration(),
                publicProps.guestUrl(e.getSlug()),
                guests.countByEventId(e.getId()),
                photos.countByEventId(e.getId()),
                albums.findByEventIdOrderByPosition(e.getId()).stream().map(AlbumView::of).toList(),
                challenges.findByEventIdOrderByPosition(e.getId()).stream().map(ChallengeView::of).toList());
    }

    private static void validateDates(EventRequest req) {
        if (req.startsAt() != null && req.endsAt() != null && req.endsAt().isBefore(req.startsAt())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La fecha de fin es anterior a la de inicio");
        }
    }
}
