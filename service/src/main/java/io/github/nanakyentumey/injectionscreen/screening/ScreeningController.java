package io.github.nanakyentumey.injectionscreen.screening;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** HTTP entry point for screening messages. */
@RestController
public class ScreeningController {

    static final int MAX_TEXT_LENGTH = 20_000;

    private final ScreeningService screeningService;

    public ScreeningController(ScreeningService screeningService) {
        this.screeningService = screeningService;
    }

    @PostMapping("/v1/screenings")
    public ScreeningResult screen(@RequestBody ScreeningRequest request) {
        requireValidText(request.text());
        return screeningService.screen(request.text());
    }

    private static void requireValidText(String text) {
        if (text == null || text.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "text must not be blank");
        }
        if (text.length() > MAX_TEXT_LENGTH) {
            throw new ResponseStatusException(
                    HttpStatus.CONTENT_TOO_LARGE,
                    "text must be at most " + MAX_TEXT_LENGTH + " characters");
        }
    }
}
