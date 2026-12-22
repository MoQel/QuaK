package edu.kit.quak.application.imports.exceptions;

import edu.kit.quak.application.common.exceptions.ResourceNotFoundException;

public class ImportNotFoundException extends ResourceNotFoundException {

    public ImportNotFoundException(String id) {
        super("Import", id);
    }
}
