package io.github.nanakyentumey.injectionscreen.screening;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class DetectorConfigurationTests {

    private final ApplicationContextRunner application =
            new ApplicationContextRunner()
                    .withUserConfiguration(DetectorConfiguration.class)
                    .withPropertyValues(
                            "screening.model-folder=src/test/resources/tiny-model",
                            "screening.max-concurrent=1",
                            "screening.max-wait=1s");

    @Test
    void usesTheKeywordDetectorWhenChosen() {
        application
                .withPropertyValues("screening.detector=keywords")
                .run(context ->
                        assertThat(context.getBean(Detector.class).name()).isEqualTo("keywords"));
    }

    @Test
    void usesTheModelWhenChosen() {
        application
                .withPropertyValues("screening.detector=protectai-v2")
                .run(context ->
                        assertThat(context.getBean(Detector.class).name())
                                .isEqualTo("protectai-v2"));
    }

    @Test
    void doesNotStartWithAnUnknownDetector() {
        application
                .withPropertyValues("screening.detector=magic")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void doesNotStartWithoutADetector() {
        application.run(context ->
                assertThat(context)
                        .getFailure()
                        .rootCause()
                        .hasMessage("screening.detector must be set"));
    }

    @Test
    void doesNotStartWithoutAnyScoringSlot() {
        application
                .withPropertyValues("screening.detector=keywords", "screening.max-concurrent=0")
                .run(context ->
                        assertThat(context)
                                .getFailure()
                                .rootCause()
                                .hasMessage("screening.max-concurrent must be at least 1"));
    }

    @Test
    void doesNotStartWhenTheModelIsMissing(@TempDir Path emptyFolder) {
        application
                .withPropertyValues(
                        "screening.detector=protectai-v2", "screening.model-folder=" + emptyFolder)
                .run(context ->
                        assertThat(context)
                                .getFailure()
                                .rootCause()
                                .hasMessageContaining("download_model.py"));
    }
}
