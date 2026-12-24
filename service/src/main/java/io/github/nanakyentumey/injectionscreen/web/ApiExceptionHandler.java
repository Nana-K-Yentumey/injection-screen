package io.github.nanakyentumey.injectionscreen.web;

import io.github.nanakyentumey.injectionscreen.screening.ServiceBusyException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import tools.jackson.core.exc.StreamConstraintsException;

/**
 * Turns every error into a problem details response (RFC 9457). The parent class handles errors
 * that Spring recognises, such as malformed JSON; this class handles everything else.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    private static final String RETRY_AFTER_SECONDS = "1";

    /** Reports a request that breaks the JSON size limits as too large, not as malformed. */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        if (exception.getCause() instanceof StreamConstraintsException) {
            HttpStatus tooLarge = HttpStatus.CONTENT_TOO_LARGE;
            ProblemDetail problem =
                    ProblemDetail.forStatusAndDetail(tooLarge, "The request is too large.");
            return handleExceptionInternal(exception, problem, headers, tooLarge, request);
        }
        return super.handleHttpMessageNotReadable(exception, headers, status, request);
    }

    /** Refusing quickly tells the caller to slow down, instead of keeping everyone waiting. */
    @ExceptionHandler(ServiceBusyException.class)
    public ResponseEntity<ProblemDetail> handleBusy() {
        ProblemDetail problem =
                ProblemDetail.forStatusAndDetail(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "The service is busy. The message was not screened.");
        return ResponseEntity.of(problem)
                .header(HttpHeaders.RETRY_AFTER, RETRY_AFTER_SECONDS)
                .build();
    }

    /** The caller gets a general message, and the cause goes to the log. */
    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception exception) {
        log.error("Unexpected error while handling a request", exception);
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR, "The message could not be screened.");
    }
}
