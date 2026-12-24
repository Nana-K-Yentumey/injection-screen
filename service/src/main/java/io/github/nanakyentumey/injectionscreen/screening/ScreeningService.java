package io.github.nanakyentumey.injectionscreen.screening;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.time.Duration;
import java.util.EnumMap;
import java.util.Map;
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

    /** A timer also counts, so these give the number of verdicts per label as well. */
    private final Map<Label, Timer> timers = new EnumMap<>(Label.class);

    public ScreeningService(
            Detector detector, ScreeningProperties properties, MeterRegistry metrics) {
        this.detector = detector;
        this.slots = new Semaphore(properties.maxConcurrent());
        this.maxWait = properties.maxWait();
        for (Label label : Label.values()) {
            timers.put(
                    label,
                    metrics.timer(
                            "screening.duration",
                            "detector",
                            detector.name(),
                            "label",
                            label.name()));
        }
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
        Duration latency = Duration.ofNanos(System.nanoTime() - startedAt);

        double score = detection.injectionScore();
        Label label = score >= THRESHOLD ? Label.INJECTION : Label.NOT_DETECTED;
        timers.get(label).record(latency);
        return new ScreeningResult(
                label,
                score,
                THRESHOLD,
                detector.name(),
                detection.windowsScanned(),
                latency.toMillis());
    }
}
