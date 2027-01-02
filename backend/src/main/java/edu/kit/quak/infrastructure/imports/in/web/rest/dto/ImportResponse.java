package edu.kit.quak.infrastructure.imports.in.web.rest.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

@Schema(description = "A pending import that waits to be claimed in the user's browser.")
public record ImportResponse(
    @Schema(description = "Unguessable id of the import.", example = "Zk3J9qT2x0bVv7mY1sQe8w") String id,
    @Schema(
        description = "Page to open in the user's browser. QuaK uses their existing session or lets them continue as a guest.",
        example = "https://quak.example.org/import/Zk3J9qT2x0bVv7mY1sQe8w"
    )
    String openUrl,
    @Schema(description = "When the import stops being available.", example = "2026-11-18T15:30:00Z") Instant expiresAt,
    @Schema(example = "MaxCut QAOA") String name,
    @Schema(example = "maxcut.qasm") String fileName,
    ImportSourceDto source
) {}
