package io.github.nanakyentumey.injectionscreen.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import io.github.nanakyentumey.injectionscreen.screening.ScreeningController;
import io.github.nanakyentumey.injectionscreen.screening.ScreeningService;
import io.github.nanakyentumey.injectionscreen.screening.ServiceBusyException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@WebMvcTest(ScreeningController.class)
@ExtendWith(OutputCaptureExtension.class)
class ApiExceptionHandlerTests {

    @Autowired private MockMvcTester mvc;

    @MockitoBean private ScreeningService screeningService;

    @Test
    void reportsMalformedJsonWithoutLoggingIt(CapturedOutput output) {
        MvcTestResult response = post("{\"text\": private-words");

        assertProblem(response, HttpStatus.BAD_REQUEST);
        assertThat(response).bodyText().doesNotContain("private-words");
        assertThat(output).doesNotContain("private-words");
    }

    @Test
    void reportsAnUnexpectedFailureWithoutItsCause() {
        when(screeningService.screen(anyString()))
                .thenThrow(new IllegalStateException("internal cause"));

        MvcTestResult response = post("{\"text\": \"hello\"}");

        assertProblem(response, HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response).bodyText().doesNotContain("internal cause");
    }

    @Test
    void tellsTheCallerWhenToRetryWhenTheServiceIsBusy() {
        when(screeningService.screen(anyString())).thenThrow(new ServiceBusyException());

        MvcTestResult response = post("{\"text\": \"hello\"}");

        assertProblem(response, HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(response).hasHeader("Retry-After", "1");
    }

    @Test
    void reportsAnUnsupportedMethod() {
        assertProblem(mvc.get().uri("/v1/screenings").exchange(), HttpStatus.METHOD_NOT_ALLOWED);
    }

    private MvcTestResult post(String json) {
        return mvc.post()
                .uri("/v1/screenings")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json)
                .exchange();
    }

    private static void assertProblem(MvcTestResult response, HttpStatus status) {
        assertThat(response).hasStatus(status);
        assertThat(response).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(response).bodyJson().extractingPath("$.status").isEqualTo(status.value());
    }
}
