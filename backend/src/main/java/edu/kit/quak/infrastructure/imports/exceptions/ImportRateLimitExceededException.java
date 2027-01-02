package edu.kit.quak.infrastructure.imports.exceptions;

import java.time.Duration;
import lombok.Getter;

@Getter
public class ImportRateLimitExceededException extends RuntimeException {

    private final Duration retryAfter;

    public ImportRateLimitExceededException(Duration retryAfter) {
        super("Too many imports, try again in a minute.");
        this.retryAfter = retryAfter;
    }
}
