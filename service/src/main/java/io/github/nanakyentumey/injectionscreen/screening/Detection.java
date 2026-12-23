package io.github.nanakyentumey.injectionscreen.screening;

/**
 * What a detector found in a text.
 *
 * @param injectionScore probability of injection, from 0 to 1
 * @param windowsScanned how many pieces the text was split into
 */
public record Detection(double injectionScore, int windowsScanned) {}
