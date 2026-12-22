package io.github.nanakyentumey.injectionscreen;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Entry point of the prompt-injection screening service. */
@SpringBootApplication
public class InjectionScreenApplication {

    public static void main(String[] args) {
        SpringApplication.run(InjectionScreenApplication.class, args);
    }
}
