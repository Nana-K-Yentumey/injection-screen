package io.github.nanakyentumey.injectionscreen.screening;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Creates the one detector that was chosen in the configuration. */
@Configuration
@EnableConfigurationProperties(ScreeningProperties.class)
public class DetectorConfiguration {

    @Bean
    Detector detector(ScreeningProperties properties) {
        return switch (properties.detector()) {
            case KEYWORDS -> new KeywordDetector();
            case PROTECTAI_V2 -> OnnxDetector.load("protectai-v2", properties.modelFolder());
        };
    }
}
