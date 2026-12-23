package io.github.nanakyentumey.injectionscreen.screening;

import ai.djl.huggingface.tokenizers.HuggingFaceTokenizer;
import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import java.io.IOException;
import java.nio.LongBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Scores text with a classification model in ONNX format. The model must return two numbers per
 * text: the first for harmless, the second for injection.
 */
public final class OnnxDetector implements Detector, AutoCloseable {

    /** The most tokens the model can read at once, including the start and end tokens. */
    static final int WINDOW_TOKENS = 512;

    static final int OVERLAP_TOKENS = 128;

    private final String name;
    private final OrtEnvironment environment;
    private final HuggingFaceTokenizer tokenizer;
    private final OrtSession session;
    private final long startToken;
    private final long endToken;

    private OnnxDetector(
            String name,
            OrtEnvironment environment,
            HuggingFaceTokenizer tokenizer,
            OrtSession session) {
        this.name = name;
        this.environment = environment;
        this.tokenizer = tokenizer;
        this.session = session;

        long[] markers = tokenizer.encode("").getIds();
        if (markers.length != 2) {
            throw new IllegalStateException("The tokenizer must add one start and one end token");
        }
        this.startToken = markers[0];
        this.endToken = markers[1];
    }

    /** Loads {@code model.onnx} and {@code tokenizer.json} from the folder. */
    public static OnnxDetector load(String name, Path folder) {
        Path modelFile = requireFile(folder.resolve("model.onnx"));
        Path tokenizerFile = requireFile(folder.resolve("tokenizer.json"));
        OrtEnvironment environment = OrtEnvironment.getEnvironment();
        try {
            HuggingFaceTokenizer tokenizer = loadTokenizer(tokenizerFile);
            OrtSession session = environment.createSession(modelFile.toString());
            return new OnnxDetector(name, environment, tokenizer, session);
        } catch (IOException | OrtException e) {
            throw new IllegalStateException("Could not load the model in " + folder, e);
        }
    }

    @Override
    public String name() {
        return name;
    }

    /** Splits the text into overlapping windows and returns the highest score among them. */
    @Override
    public Detection detect(String text) {
        long[] tokens = tokenizer.encode(text, false, false).getIds();
        List<long[]> windows = TokenWindows.split(tokens, WINDOW_TOKENS - 2, OVERLAP_TOKENS);
        double highestScore = 0;
        for (long[] window : windows) {
            highestScore = Math.max(highestScore, score(withMarkers(window)));
        }
        return new Detection(highestScore, windows.size());
    }

    @Override
    public void close() throws OrtException {
        tokenizer.close();
        session.close();
    }

    private long[] withMarkers(long[] window) {
        long[] tokenIds = new long[window.length + 2];
        tokenIds[0] = startToken;
        System.arraycopy(window, 0, tokenIds, 1, window.length);
        tokenIds[tokenIds.length - 1] = endToken;
        return tokenIds;
    }

    private double score(long[] tokenIds) {
        long[] attentionMask = new long[tokenIds.length];
        Arrays.fill(attentionMask, 1);
        try (OnnxTensor ids = asSingleRow(tokenIds);
                OnnxTensor mask = asSingleRow(attentionMask);
                OrtSession.Result result =
                        session.run(Map.of("input_ids", ids, "attention_mask", mask))) {
            float[] logits = ((float[][]) result.get(0).getValue())[0];
            return injectionProbability(logits[0], logits[1]);
        } catch (OrtException e) {
            throw new IllegalStateException("The model could not score the text", e);
        }
    }

    /** The model expects a table with one row per text, and we score one text at a time. */
    private OnnxTensor asSingleRow(long[] values) throws OrtException {
        return OnnxTensor.createTensor(
                environment, LongBuffer.wrap(values), new long[] {1, values.length});
    }

    /** Softmax for two values: turns the model's raw numbers into a probability. */
    static double injectionProbability(double harmless, double injection) {
        double probability = 1 / (1 + Math.exp(harmless - injection));
        if (Double.isNaN(probability)) {
            // NaN is never "at or above the threshold", so it would look like a clean result.
            throw new IllegalStateException("The model returned a score that is not a number");
        }
        return probability;
    }

    /**
     * Ignores the padding and truncation settings saved in the tokenizer file. Padding changes the
     * scores, and truncation would drop text without anyone noticing.
     */
    private static HuggingFaceTokenizer loadTokenizer(Path file) throws IOException {
        // On Amazon servers this library reports its use to its authors unless told not to.
        System.setProperty("OPT_OUT_TRACKING", "true");
        return HuggingFaceTokenizer.builder()
                .optTokenizerPath(file)
                .optPadding(false)
                .optTruncation(false)
                .build();
    }

    private static Path requireFile(Path file) {
        if (!Files.isRegularFile(file)) {
            throw new IllegalStateException(
                    file + " is missing. Get it with: python tools/download_model.py");
        }
        return file;
    }
}
