package io.github.nanakyentumey.injectionscreen.screening;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.time.Duration;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Scores a message and turns the score into a verdict. */
@Service
public class ScreeningService {

    static final double THRESHOLD = 0.5;

    private static final Logger log = LoggerFactory.getLogger(ScreeningService.class);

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
        // Never log the text itself: it can be private, and an attacker may have written it.
        log.info(
                "Screened a message: characters={} windows={} latencyMs={}",
                text.length(),
                detection.windowsScanned(),
                latency.toMillis());
        return new ScreeningResult(
                label,
                score,
                THRESHOLD,
                detector.name(),
                detection.windowsScanned(),
                latency.toMillis());
    }
}
