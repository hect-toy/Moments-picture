package app.moments.photo;

import app.moments.event.EventService;
import app.moments.guest.GuestService;
import app.moments.photo.PhotoService.PhotoView;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/events/{slug}/photos")
public class PhotoController {

    public static final String GUEST_TOKEN = "X-Guest-Token";

    private final EventService events;
    private final GuestService guests;
    private final PhotoService photos;

    public PhotoController(EventService events, GuestService guests, PhotoService photos) {
        this.events = events;
        this.guests = guests;
        this.photos = photos;
    }

    /** Una foto por petición: si falla una, las demás siguen y el navegador reintenta solo esa. */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public PhotoView upload(@PathVariable String slug,
                            @RequestHeader(value = GUEST_TOKEN, required = false) String token,
                            @RequestPart("file") MultipartFile file,
                            @RequestParam(required = false) UUID albumId,
                            @RequestParam(required = false) UUID challengeId) {
        var event = events.bySlug(slug);
        var guest = guests.authenticate(event, token);
        return photos.upload(event, guest, file, albumId, challengeId);
    }

    @GetMapping("/mine")
    public List<PhotoView> mine(@PathVariable String slug,
                                @RequestHeader(value = GUEST_TOKEN, required = false) String token) {
        var event = events.bySlug(slug);
        return photos.mine(guests.authenticate(event, token));
    }
}
