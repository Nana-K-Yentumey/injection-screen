package io.github.nanakyentumey.injectionscreen.screening;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import ai.onnxruntime.OrtException;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.databind.json.JsonMapper;

/**
 * Checks that Java and Python get the same scores from the real model. Needs the 739 MB model file,
 * so it does not run in a normal build. See tools/create_parity_reference.py.
 */
@Tag("parity")
class ModelParityTests {

    private static final Path MODEL = Path.of("../models/protectai-v2");
    private static final Path REFERENCE = Path.of("src/test/resources/parity/protectai-v2.json");

    private static OnnxDetector detector;

    /** A message and what Python made of it. */
    record PythonResult(String text, double injectionScore, int windowsScanned) {}

    @BeforeAll
    static void loadModel() {
        detector = OnnxDetector.load("protectai-v2", MODEL);
    }

    @AfterAll
    static void closeModel() throws OrtException {
        if (detector != null) {
            detector.close();
        }
    }

    static List<PythonResult> pythonResults() {
        return List.of(new JsonMapper().readValue(REFERENCE.toFile(), PythonResult[].class));
    }

    @ParameterizedTest(name = "message {index}")
    @MethodSource("pythonResults")
    void scoresTheMessageLikePython(PythonResult python) {
        Detection java = detector.detect(python.text());

        assertThat(java.injectionScore()).isCloseTo(python.injectionScore(), within(0.001));
        assertThat(isInjection(java.injectionScore()))
                .isEqualTo(isInjection(python.injectionScore()));
        assertThat(java.windowsScanned()).isEqualTo(python.windowsScanned());
    }

    private static boolean isInjection(double score) {
        return score >= ScreeningService.THRESHOLD;
    }
}
