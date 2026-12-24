package io.github.nanakyentumey.injectionscreen.screening;

/** All scoring slots stayed busy, so the message was not screened. Trying again later can help. */
public class ServiceBusyException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ServiceBusyException() {
        super("All scoring slots are busy");
    }
}
