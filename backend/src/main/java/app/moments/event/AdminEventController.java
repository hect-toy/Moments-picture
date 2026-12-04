package app.moments.event;

import app.moments.auth.OrganizerPrincipal;
import app.moments.config.PublicProperties;
import app.moments.event.EventDtos.AlbumRequest;
import app.moments.event.EventDtos.AlbumView;
import app.moments.event.EventDtos.ChallengeRequest;
import app.moments.event.EventDtos.ChallengeUpdate;
import app.moments.event.EventDtos.ChallengeView;
import app.moments.event.EventDtos.EventDetail;
import app.moments.event.EventDtos.EventRequest;
import app.moments.event.EventDtos.EventSummary;
import app.moments.qr.QrService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/events")
public class AdminEventController {

    private final EventService service;
    private final QrService qr;
    private final PublicProperties publicProps;

    public AdminEventController(EventService service, QrService qr, PublicProperties publicProps) {
        this.service = service;
        this.qr = qr;
        this.publicProps = publicProps;
    }

    @GetMapping
    public List<EventSummary> list(@AuthenticationPrincipal OrganizerPrincipal me) {
        return service.list(me.id());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EventDetail create(@AuthenticationPrincipal OrganizerPrincipal me, @Valid @RequestBody EventRequest body) {
        return service.create(me.id(), body);
    }

    @GetMapping("/{id}")
    public EventDetail get(@AuthenticationPrincipal OrganizerPrincipal me, @PathVariable UUID id) {
        return service.get(me.id(), id);
    }

    @PutMapping("/{id}")
    public EventDetail update(@AuthenticationPrincipal OrganizerPrincipal me, @PathVariable UUID id,
                              @Valid @RequestBody EventRequest body) {
        return service.update(me.id(), id, body);
    }

    @PostMapping("/{id}/albums")
    @ResponseStatus(HttpStatus.CREATED)
    public AlbumView addAlbum(@AuthenticationPrincipal OrganizerPrincipal me, @PathVariable UUID id,
                              @Valid @RequestBody AlbumRequest body) {
        return service.addAlbum(me.id(), id, body);
    }

    @PostMapping("/{id}/challenges")
    @ResponseStatus(HttpStatus.CREATED)
    public ChallengeView addChallenge(@AuthenticationPrincipal OrganizerPrincipal me, @PathVariable UUID id,
                                      @Valid @RequestBody ChallengeRequest body) {
        return service.addChallenge(me.id(), id, body);
    }

    @PatchMapping("/{id}/challenges/{challengeId}")
    public ChallengeView updateChallenge(@AuthenticationPrincipal OrganizerPrincipal me, @PathVariable UUID id,
                                         @PathVariable UUID challengeId, @Valid @RequestBody ChallengeUpdate body) {
        return service.setChallengeActive(me.id(), id, challengeId, body.active());
    }

    @GetMapping(value = "/{id}/qr.svg", produces = "image/svg+xml")
    public ResponseEntity<String> qr(@AuthenticationPrincipal OrganizerPrincipal me, @PathVariable UUID id) {
        var event = service.owned(me.id(), id);
        return ResponseEntity.ok()
                .contentType(MediaType.valueOf("image/svg+xml"))
                .body(qr.svg(publicProps.guestUrl(event.getSlug())));
    }
}
