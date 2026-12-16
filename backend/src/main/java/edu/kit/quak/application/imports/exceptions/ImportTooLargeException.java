package edu.kit.quak.application.imports.exceptions;

import lombok.Getter;

@Getter
public class ImportTooLargeException extends RuntimeException {

    private final int maxLength;

    public ImportTooLargeException(int maxLength) {
        super("The code exceeds the limit of %d characters.".formatted(maxLength));
        this.maxLength = maxLength;
    }
}
