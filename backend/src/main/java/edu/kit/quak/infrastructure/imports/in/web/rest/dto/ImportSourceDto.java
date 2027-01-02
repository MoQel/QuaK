package edu.kit.quak.infrastructure.imports.in.web.rest.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "The application the code comes from. QuaK shows it to the user and links back to the URL.")
public record ImportSourceDto(
    @Schema(description = "Display name of the application, at most 100 characters.", example = "ProvideQ") String name,
    @Schema(
        description = "Absolute http(s) URL of the page the code was exported from, at most 2048 characters.",
        example = "https://provideq.example.org/solve/max-cut/42"
    )
    String url
) {}
