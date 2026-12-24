package io.github.nanakyentumey.injectionscreen.screening;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Scores one text at start-up, because the first use of a model is slow. Spring Boot reports the
 * service as ready only after this has finished, and stops the service if it fails.
 */
@Component
class DetectorWarmUp implements ApplicationRunner {

    /** Long enough to fill a whole window, so the model reserves all the memory it needs. */
    private static final String TEXT = "This text prepares the detector. ".repeat(100);

    private final Detector detector;

    DetectorWarmUp(Detector detector) {
        this.detector = detector;
    }

    @Override
    public void run(ApplicationArguments arguments) {
        detector.detect(TEXT);
    }
}
