package app.moments.event;

import app.moments.event.EventDtos.PublicEvent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/events")
public class PublicEventController {

    private final EventService service;

    public PublicEventController(EventService service) {
        this.service = service;
    }

    @GetMapping("/{slug}")
    public PublicEvent get(@PathVariable String slug) {
        return service.publicEvent(slug);
    }
}
