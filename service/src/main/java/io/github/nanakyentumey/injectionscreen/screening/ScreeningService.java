package io.github.nanakyentumey.injectionscreen.screening;

import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Service;

/** Scores a message and turns the score into a verdict. */
@Service
public class ScreeningService {

    private static final double THRESHOLD = 0.5;

    private final KeywordDetector detector;

    public ScreeningService(KeywordDetector detector) {
        this.detector = detector;
    }

    public ScreeningResult screen(String text) {
        long startedAt = System.nanoTime();
        double score = detector.score(text);
        long latencyMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt);

        Label label = score >= THRESHOLD ? Label.INJECTION : Label.NOT_DETECTED;
        return new ScreeningResult(label, score, THRESHOLD, KeywordDetector.NAME, 1, latencyMs);
    }
}
