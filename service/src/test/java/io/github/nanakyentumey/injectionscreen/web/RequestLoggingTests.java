package io.github.nanakyentumey.injectionscreen.web;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.nanakyentumey.injectionscreen.screening.Detection;
import io.github.nanakyentumey.injectionscreen.screening.Detector;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class RequestLoggingTests {

    @Autowired private MockMvcTester mvc;

    /** Covers a normal answer, a failure while scoring, malformed JSON and a blank text. */
    @ParameterizedTest
    @ValueSource(
            strings = {
                "{\"text\": \"private-words\"}",
                "{\"text\": \"private-words fail\"}",
                "{\"text\": private-words",
                "{\"text\": \" \", \"note\": \"private-words\"}"
            })
    void neverLogsTheMessage(String json, CapturedOutput output) {
        assertThat(requestId(post(json))).hasSize(36);

        assertThat(output).doesNotContain("private-words");
    }

    @Test
    void logsEachScreeningWithItsRequestId(CapturedOutput output) {
        String requestId = requestId(post("{\"text\": \"hello\"}"));

        assertThat(output.getOut().lines())
                .anyMatch(line ->
                        line.contains(requestId) && line.contains("characters=5 windows=1"));
    }

    @Test
    void logsAFailureWithItsRequestId(CapturedOutput output) {
        String requestId = requestId(post("{\"text\": \"fail\"}"));

        assertThat(output.getOut().lines())
                .anyMatch(line -> line.contains(requestId) && line.contains("Unexpected error"));
    }

    @Test
    void ignoresAnIdFromTheCaller() {
        MvcTestResult response =
                mvc.get().uri("/readyz").header("X-Request-Id", "chosen-by-caller").exchange();

        assertThat(requestId(response)).isNotEqualTo("chosen-by-caller");
    }

    private MvcTestResult post(String json) {
        return mvc.post()
                .uri("/v1/screenings")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json)
                .exchange();
    }

    private static String requestId(MvcTestResult response) {
        return response.getResponse().getHeader("X-Request-Id");
    }

    @TestConfiguration
    static class Configuration {

        /** Fails when a text contains the word "fail". */
        @Bean
        @Primary
        Detector failingDetector() {
            return new Detector() {
                @Override
                public String name() {
                    return "pretend";
                }

                @Override
                public Detection detect(String text) {
                    if (text.contains("fail")) {
                        throw new IllegalStateException("scoring failed");
                    }
                    return new Detection(0, 1);
                }
            };
        }
    }
}
