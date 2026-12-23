package io.github.nanakyentumey.injectionscreen.screening;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Splits a long list of tokens into pieces that fit the model. */
final class TokenWindows {

    private TokenWindows() {}

    /**
     * Each window repeats the last {@code overlap} tokens of the one before it. A phrase of up to
     * that length is therefore never cut in half in every window.
     */
    static List<long[]> split(long[] tokens, int size, int overlap) {
        if (overlap < 0 || overlap >= size) {
            throw new IllegalArgumentException("overlap must be from 0 to size - 1");
        }
        List<long[]> windows = new ArrayList<>();
        int start = 0;
        int end;
        do {
            end = Math.min(start + size, tokens.length);
            windows.add(Arrays.copyOfRange(tokens, start, end));
            start += size - overlap;
        } while (end < tokens.length);
        return windows;
    }
}
