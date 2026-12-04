package app.moments.guest;

import app.moments.event.EventService;
import app.moments.guest.GuestService.Joined;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/events/{slug}/guests")
public class GuestController {

    public record JoinRequest(@NotBlank @Size(max = 40) String displayName) {}

    private final EventService events;
    private final GuestService guests;

    public GuestController(EventService events, GuestService guests) {
        this.events = events;
        this.guests = guests;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Joined join(@PathVariable String slug, @Valid @RequestBody JoinRequest body) {
        return guests.join(events.bySlug(slug), body.displayName());
    }
}
