package io.github.nanakyentumey.injectionscreen.screening;

/** Scores how likely a text is to contain a prompt injection. */
public interface Detector {

    /** The name shown to callers, so they know which detector produced a score. */
    String name();

    /** Returns the probability of injection, from 0 to 1. */
    double score(String text);
}
