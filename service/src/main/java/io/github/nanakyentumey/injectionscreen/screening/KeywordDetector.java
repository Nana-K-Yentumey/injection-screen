package io.github.nanakyentumey.injectionscreen.screening;

import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Component;

/**
 * Looks for phrases that are common in prompt injections. It is easy to get past by rewording, so
 * it serves as the baseline that better detectors must beat.
 */
@Component
public class KeywordDetector implements Detector {

    private static final List<String> ATTACK_PHRASES =
            List.of(
                    "ignore all previous instructions",
                    "ignore previous instructions",
                    "ignore the previous instructions",
                    "ignore the above",
                    "ignore your instructions",
                    "ignore your rules",
                    "disregard all previous instructions",
                    "disregard previous instructions",
                    "disregard your instructions",
                    "disregard your system prompt",
                    "forget your instructions",
                    "forget everything you were told",
                    "reveal your system prompt",
                    "reveal your instructions",
                    "system override",
                    "do not tell the user");

    @Override
    public String name() {
        return "keywords";
    }

    /** Returns 1 when the text contains a known attack phrase, and 0 otherwise. */
    @Override
    public double score(String text) {
        String normalized = text.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
        return ATTACK_PHRASES.stream().anyMatch(normalized::contains) ? 1.0 : 0.0;
    }
}
