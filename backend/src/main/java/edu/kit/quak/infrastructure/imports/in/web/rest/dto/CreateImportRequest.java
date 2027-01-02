package edu.kit.quak.infrastructure.imports.in.web.rest.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "OpenQASM code to open in QuaK.")
public record CreateImportRequest(
    @Schema(
        description = "OpenQASM source, stored unchanged. Limited to 262144 characters by default.",
        requiredMode = Schema.RequiredMode.REQUIRED,
        example = "OPENQASM 3.0;\ninclude \"stdgates.inc\";\nqubit[2] q;\nbit[2] c;\nh q[0];\ncx q[0], q[1];\nc = measure q;\n"
    )
    @NotBlank
    String code,
    @Schema(
        description = "Name of the project QuaK suggests, at most 100 characters. " +
            "Defaults to the file name without extension, or to \"Imported circuit\".",
        example = "MaxCut QAOA"
    )
    String name,
    @Schema(
        description = "Name of the file created in the project. The .qasm extension is added when missing. " +
            "At most 100 characters including the extension, no path separators or reserved characters. Defaults to the name.",
        example = "maxcut.qasm"
    )
    String fileName,
    @Valid ImportSourceDto source
) {}
