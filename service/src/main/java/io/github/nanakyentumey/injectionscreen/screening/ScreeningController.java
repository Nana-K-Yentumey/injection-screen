package io.github.nanakyentumey.injectionscreen.screening;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** HTTP entry point for screening messages. */
@RestController
public class ScreeningController {

    private final ScreeningService screeningService;

    public ScreeningController(ScreeningService screeningService) {
        this.screeningService = screeningService;
    }

    @PostMapping("/v1/screenings")
    public ScreeningResult screen(@RequestBody ScreeningRequest request) {
        return screeningService.screen(request.text());
    }
}
