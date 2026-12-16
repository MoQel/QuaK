package edu.kit.quak.application.imports.ports.in;

/** The file a claimed import was saved as. */
public record ClaimImportResult(String projectId, String fileId, String fileName) {}
