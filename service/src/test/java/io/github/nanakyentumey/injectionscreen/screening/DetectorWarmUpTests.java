package io.github.nanakyentumey.injectionscreen.screening;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.availability.ApplicationAvailability;
import org.springframework.boot.availability.ReadinessState;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@SpringBootTest
class DetectorWarmUpTests {

    @Autowired private RecordingDetector detector;
    @Autowired private ApplicationAvailability availability;

    @Test
    void isReadyOnlyAfterTheDetectorHasScoredAText() {
        assertThat(detector.stateDuringFirstUse).isEqualTo(ReadinessState.REFUSING_TRAFFIC);
        assertThat(availability.getReadinessState()).isEqualTo(ReadinessState.ACCEPTING_TRAFFIC);
    }

    @TestConfiguration
    static class Configuration {

        @Bean
        @Primary
        RecordingDetector recordingDetector(ApplicationAvailability availability) {
            return new RecordingDetector(availability);
        }
    }

    /** Remembers whether the service called itself ready when the detector was first used. */
    static class RecordingDetector implements Detector {

        private final ApplicationAvailability availability;
        private ReadinessState stateDuringFirstUse;

        RecordingDetector(ApplicationAvailability availability) {
            this.availability = availability;
        }

        @Override
        public String name() {
            return "recording";
        }

        @Override
        public Detection detect(String text) {
            if (stateDuringFirstUse == null) {
                stateDuringFirstUse = availability.getReadinessState();
            }
            return new Detection(0, 1);
        }
    }
}
