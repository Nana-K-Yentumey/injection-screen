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
import java.util.Map;

/**
 * Scores text with a classification model in ONNX format. The model must return two numbers per
 * text: the first for harmless, the second for injection.
 */
public final class OnnxDetector implements Detector, AutoCloseable {

    static final int MAX_TOKENS = 512;

    private final String name;
    private final OrtEnvironment environment;
    private final HuggingFaceTokenizer tokenizer;
    private final OrtSession session;

    private OnnxDetector(
            String name,
            OrtEnvironment environment,
            HuggingFaceTokenizer tokenizer,
            OrtSession session) {
        this.name = name;
        this.environment = environment;
        this.tokenizer = tokenizer;
        this.session = session;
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

    @Override
    public double score(String text) {
        long[] tokenIds = tokenizer.encode(text).getIds();
        if (tokenIds.length > MAX_TOKENS) {
            throw new IllegalStateException(
                    "The text has " + tokenIds.length + " tokens, but the limit is " + MAX_TOKENS);
        }
        return score(tokenIds);
    }

    @Override
    public void close() throws OrtException {
        tokenizer.close();
        session.close();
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
    private static double injectionProbability(double harmless, double injection) {
        return 1 / (1 + Math.exp(harmless - injection));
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
