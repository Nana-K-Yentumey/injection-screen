package io.github.nanakyentumey.injectionscreen.screening;

import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Service;

/** Scores a message and turns the score into a verdict. */
@Service
public class ScreeningService {

    private static final double THRESHOLD = 0.5;

    private final Detector detector;

    public ScreeningService(Detector detector) {
        this.detector = detector;
    }

    public ScreeningResult screen(String text) {
        long startedAt = System.nanoTime();
        Detection detection = detector.detect(text);
        long latencyMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt);

        double score = detection.injectionScore();
        Label label = score >= THRESHOLD ? Label.INJECTION : Label.NOT_DETECTED;
        return new ScreeningResult(
                label, score, THRESHOLD, detector.name(), detection.windowsScanned(), latencyMs);
    }
}
