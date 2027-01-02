package edu.kit.quak.core.imports.exceptions;

import edu.kit.quak.core.common.exception.DomainRuleViolationException;

public class InvalidImportException extends DomainRuleViolationException {

    public InvalidImportException(String message) {
        super(message);
    }
}
