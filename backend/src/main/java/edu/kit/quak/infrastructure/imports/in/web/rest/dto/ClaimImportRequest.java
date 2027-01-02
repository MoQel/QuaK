package edu.kit.quak.infrastructure.imports.in.web.rest.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Where to add an import.")
public record ClaimImportRequest(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) @NotNull Target target,
    @Schema(description = "Name of the new project. Defaults to the import's name.", example = "MaxCut QAOA") String projectName,
    @Schema(description = "Project to add the file to, required for EXISTING_PROJECT.", example = "p-0b5c...") String projectId
) {
    public enum Target {
        NEW_PROJECT,
        EXISTING_PROJECT,
    }
}
