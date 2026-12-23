package io.github.nanakyentumey.injectionscreen.screening;

/**
 * The outcome of screening one message.
 *
 * @param injectionScore probability of injection from 0 to 1, whatever the label
 * @param threshold the score from which a message is labelled {@link Label#INJECTION}
 * @param windowsScanned how many pieces the message was split into
 */
public record ScreeningResult(
        Label label,
        double injectionScore,
        double threshold,
        String detector,
        int windowsScanned,
        long latencyMs) {}
