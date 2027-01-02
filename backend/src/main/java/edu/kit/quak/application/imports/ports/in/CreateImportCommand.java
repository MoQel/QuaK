package edu.kit.quak.application.imports.ports.in;

/** What an external application hands over. Only {@code code} is required. */
public record CreateImportCommand(String code, String name, String fileName, String sourceName, String sourceUrl) {}
