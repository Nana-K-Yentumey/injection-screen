package io.github.nanakyentumey.injectionscreen.screening;

/** Scores how likely a text is to contain a prompt injection. */
public interface Detector {

    /** The name shown to callers, so they know which detector produced a score. */
    String name();

    /** Scores the whole text, or throws an exception if it cannot. */
    Detection detect(String text);
}
