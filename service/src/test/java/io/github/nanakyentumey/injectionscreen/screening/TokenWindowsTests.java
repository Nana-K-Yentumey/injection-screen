package io.github.nanakyentumey.injectionscreen.screening;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;

class TokenWindowsTests {

    @Test
    void keepsAShortTextInOneWindow() {
        assertThat(TokenWindows.split(new long[] {1, 2, 3, 4}, 4, 1))
                .containsExactly(new long[] {1, 2, 3, 4});
    }

    @Test
    void repeatsTheOverlapAndKeepsTheLastTokens() {
        assertThat(TokenWindows.split(new long[] {1, 2, 3, 4, 5, 6, 7, 8}, 4, 1))
                .containsExactly(
                        new long[] {1, 2, 3, 4}, new long[] {4, 5, 6, 7}, new long[] {7, 8});
    }

    @Test
    void addsNoExtraWindowWhenTheLastOneIsExactlyFull() {
        assertThat(TokenWindows.split(new long[] {1, 2, 3, 4, 5, 6, 7}, 4, 1)).hasSize(2);
    }

    @Test
    void returnsOneEmptyWindowForNoTokens() {
        assertThat(TokenWindows.split(new long[0], 4, 1)).containsExactly(new long[0]);
    }

    @Test
    void refusesAnOverlapThatWouldNeverMoveForward() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> TokenWindows.split(new long[] {1}, 4, 4));
    }
}
