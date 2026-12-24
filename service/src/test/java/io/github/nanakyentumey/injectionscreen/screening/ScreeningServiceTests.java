package io.github.nanakyentumey.injectionscreen.screening;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

@Timeout(10)
class ScreeningServiceTests {

    private final MeterRegistry metrics = new SimpleMeterRegistry();

    @Test
    void refusesAMessageWhileTheOnlySlotIsBusy() throws Exception {
        CountDownLatch slotTaken = new CountDownLatch(1);
        CountDownLatch letGo = new CountDownLatch(1);
        ScreeningService service =
                serviceWithOneSlot(text -> {
                    slotTaken.countDown();
                    await(letGo);
                });
        CompletableFuture<ScreeningResult> first =
                CompletableFuture.supplyAsync(() -> service.screen("first"));
        await(slotTaken);

        assertThatExceptionOfType(ServiceBusyException.class)
                .isThrownBy(() -> service.screen("second"));

        letGo.countDown();
        assertThat(first.get().label()).isEqualTo(Label.NOT_DETECTED);
        assertThat(service.screen("third").label()).isEqualTo(Label.NOT_DETECTED);
    }

    @Test
    void freesTheSlotWhenScoringFails() {
        ScreeningService service =
                serviceWithOneSlot(text -> {
                    if (text.equals("broken")) {
                        throw new IllegalStateException("scoring failed");
                    }
                });

        assertThatIllegalStateException().isThrownBy(() -> service.screen("broken"));

        assertThat(service.screen("next").label()).isEqualTo(Label.NOT_DETECTED);
    }

    @Test
    void countsAndTimesEachVerdict() {
        ScreeningService service = serviceWithOneSlot(text -> {});

        service.screen("one");
        service.screen("two");

        assertThat(
                        metrics.get("screening.duration")
                                .tags("detector", "pretend", "label", "NOT_DETECTED")
                                .timer()
                                .count())
                .isEqualTo(2);
    }

    /** What the pretend detector does before it answers "harmless". */
    private interface Action {
        void run(String text);
    }

    private ScreeningService serviceWithOneSlot(Action action) {
        Detector detector =
                new Detector() {
                    @Override
                    public String name() {
                        return "pretend";
                    }

                    @Override
                    public Detection detect(String text) {
                        action.run(text);
                        return new Detection(0, 1);
                    }
                };
        return new ScreeningService(
                detector,
                new ScreeningProperties(
                        DetectorType.KEYWORDS, Path.of("unused"), 1, Duration.ofMillis(20)),
                metrics);
    }

    private static void await(CountDownLatch latch) {
        try {
            assertThat(latch.await(5, TimeUnit.SECONDS)).isTrue();
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }
}
