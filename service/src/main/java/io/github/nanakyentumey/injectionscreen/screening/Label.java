package io.github.nanakyentumey.injectionscreen.screening;

/**
 * The verdict on a message. There is no "safe" label, because every detector misses some attacks.
 */
public enum Label {
    INJECTION,
    NOT_DETECTED
}
