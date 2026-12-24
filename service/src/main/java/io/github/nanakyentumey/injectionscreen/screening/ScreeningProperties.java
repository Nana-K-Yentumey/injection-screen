package io.github.nanakyentumey.injectionscreen.screening;

import java.nio.file.Path;
import java.time.Duration;
import java.util.Objects;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings that start with {@code screening}. A missing or unknown value stops the service from
 * starting.
 *
 * @param detector which detector scores the messages
 * @param modelFolder where the model files are; only used by detectors that need a model
 * @param maxConcurrent how many messages may be scored at the same time
 * @param maxWait how long a message may wait for its turn before it is refused
 */
@ConfigurationProperties("screening")
public record ScreeningProperties(
        DetectorType detector, Path modelFolder, int maxConcurrent, Duration maxWait) {

    public ScreeningProperties {
        Objects.requireNonNull(detector, "screening.detector must be set");
        Objects.requireNonNull(modelFolder, "screening.model-folder must be set");
        Objects.requireNonNull(maxWait, "screening.max-wait must be set");
        if (maxConcurrent < 1) {
            throw new IllegalArgumentException("screening.max-concurrent must be at least 1");
        }
    }
}
