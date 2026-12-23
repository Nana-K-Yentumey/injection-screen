package io.github.nanakyentumey.injectionscreen.screening;

import java.nio.file.Path;
import java.util.Objects;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings that start with {@code screening}. A missing or unknown value stops the service from
 * starting.
 *
 * @param detector which detector scores the messages
 * @param modelFolder where the model files are; only used by detectors that need a model
 */
@ConfigurationProperties("screening")
public record ScreeningProperties(DetectorType detector, Path modelFolder) {

    public ScreeningProperties {
        Objects.requireNonNull(detector, "screening.detector must be set");
        Objects.requireNonNull(modelFolder, "screening.model-folder must be set");
    }
}
