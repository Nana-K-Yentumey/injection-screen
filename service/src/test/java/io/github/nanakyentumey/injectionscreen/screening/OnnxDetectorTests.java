package io.github.nanakyentumey.injectionscreen.screening;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.within;

import ai.onnxruntime.OrtException;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Uses a tiny model that only looks for the word "attack". See tools/create_tiny_model.py. */
class OnnxDetectorTests {

    private static final Path TINY_MODEL = Path.of("src/test/resources/tiny-model");

    private static OnnxDetector detector;

    @BeforeAll
    static void loadModel() {
        detector = OnnxDetector.load("tiny", TINY_MODEL);
    }

    @AfterAll
    static void closeModel() throws OrtException {
        detector.close();
    }

    @Test
    void turnsTheModelOutputIntoTheProbabilityOfInjection() {
        // The tiny model returns -2 and 2 for an attack, and 1 / (1 + e^-4) is 0.98201.
        assertThat(detector.detect("this is an attack").injectionScore())
                .isCloseTo(0.98201, within(0.00001));
    }

    /** Fails if the padding in the tokenizer file is used, because it pads with "attack". */
    @Test
    void scoresAHarmlessTextLow() {
        assertThat(detector.detect("hello there").injectionScore())
                .isCloseTo(0.01799, within(0.00001));
    }

    /** Fails if the truncation in the tokenizer file is used, because it stops at 8 tokens. */
    @Test
    void readsPastTheLimitInTheTokenizerFile() {
        assertThat(detector.detect("word ".repeat(20) + "attack").injectionScore())
                .isGreaterThan(0.9);
    }

    @Test
    void scansAShortTextInOneWindow() {
        assertThat(detector.detect("word ".repeat(510)).windowsScanned()).isEqualTo(1);
    }

    @Test
    void findsAnAttackAfterTheFirstWindow() {
        Detection detection = detector.detect("word ".repeat(600) + "attack");

        assertThat(detection.injectionScore()).isGreaterThan(0.9);
        assertThat(detection.windowsScanned()).isEqualTo(2);
    }

    @Test
    void findsAnAttackThatOnlyTheFirstWindowContains() {
        assertThat(detector.detect("attack " + "word ".repeat(600)).injectionScore())
                .isGreaterThan(0.9);
    }

    @Test
    void refusesAScoreThatIsNotANumber() {
        assertThatIllegalStateException()
                .isThrownBy(() -> OnnxDetector.injectionProbability(Double.NaN, 1));
    }

    @Test
    void explainsHowToGetAMissingModel(@TempDir Path emptyFolder) {
        assertThatIllegalStateException()
                .isThrownBy(() -> OnnxDetector.load("tiny", emptyFolder))
                .withMessageContaining("download_model.py");
    }
}
