package io.github.nanakyentumey.injectionscreen.screening;

import java.time.Duration;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Service;

/** Scores a message and turns the score into a verdict. */
@Service
public class ScreeningService {

    static final double THRESHOLD = 0.5;

    private final Detector detector;
    private final Semaphore slots;
    private final Duration maxWait;

    public ScreeningService(Detector detector, ScreeningProperties properties) {
        this.detector = detector;
        this.slots = new Semaphore(properties.maxConcurrent());
        this.maxWait = properties.maxWait();
    }

    /**
     * Screens one message.
     *
     * @throws ServiceBusyException if no scoring slot becomes free in time
     */
    public ScreeningResult screen(String text) {
        takeSlot();
        try {
            return score(text);
        } finally {
            slots.release();
        }
    }

    private void takeSlot() {
        try {
            if (!slots.tryAcquire(maxWait.toMillis(), TimeUnit.MILLISECONDS)) {
                throw new ServiceBusyException();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for a scoring slot", e);
        }
    }

    private ScreeningResult score(String text) {
        long startedAt = System.nanoTime();
        Detection detection = detector.detect(text);
        long latencyMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt);

        double score = detection.injectionScore();
        Label label = score >= THRESHOLD ? Label.INJECTION : Label.NOT_DETECTED;
        return new ScreeningResult(
                label, score, THRESHOLD, detector.name(), detection.windowsScanned(), latencyMs);
    }
}
