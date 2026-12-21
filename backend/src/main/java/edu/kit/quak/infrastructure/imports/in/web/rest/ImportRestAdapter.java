package edu.kit.quak.infrastructure.imports.in.web.rest;

import edu.kit.quak.application.imports.ports.in.ImportServicePort;
import edu.kit.quak.core.imports.model.PendingImport;
import edu.kit.quak.infrastructure.config.PublicApiPaths;
import edu.kit.quak.infrastructure.imports.exceptions.ImportRateLimitExceededException;
import edu.kit.quak.infrastructure.imports.in.web.rest.dto.CreateImportRequest;
import edu.kit.quak.infrastructure.imports.in.web.rest.dto.ImportResponse;
import edu.kit.quak.infrastructure.imports.in.web.rest.mapper.ImportDtoMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * Public entry point for external applications that want to open OpenQASM code in QuaK. It needs
 * no authentication and never touches the caller's session; the user picks the target project
 * after opening {@code openUrl} in the browser.
 */
@RestController
@RequestMapping(PublicApiPaths.IMPORTS)
@SecurityRequirements
@Tag(name = "Import", description = PublicApiPaths.IMPORT_TAG_DESCRIPTION)
public class ImportRestAdapter {

    private static final String PROBLEM_JSON = MediaType.APPLICATION_PROBLEM_JSON_VALUE;

    private final ImportServicePort importService;
    private final ImportRateLimiter rateLimiter;
    private final ImportDtoMapper mapper;
    private final String frontendUrl;

    public ImportRestAdapter(
        ImportServicePort importService,
        ImportRateLimiter rateLimiter,
        ImportDtoMapper mapper,
        @Value("${app.frontend.url}") String frontendUrl
    ) {
        this.importService = importService;
        this.rateLimiter = rateLimiter;
        this.mapper = mapper;
        this.frontendUrl = frontendUrl.endsWith("/") ? frontendUrl.substring(0, frontendUrl.length() - 1) : frontendUrl;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
        operationId = "createImport",
        summary = "Hand over OpenQASM code",
        description = """
        Stores the code for a limited time, 30 minutes by default. Open the returned `openUrl` in the user's browser to let \
        them add the code to a project. The import can be opened once.

        The code is not checked against the OpenQASM grammar here. QuaK shows any errors once the \
        user opens the file.

        Send the request without credentials. The endpoint is rate limited per client address."""
    )
    @ApiResponse(responseCode = "201", description = "Import created, its URL is in the Location header")
    @ApiResponse(
        responseCode = "400",
        description = "Malformed JSON or missing code",
        content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class))
    )
    @ApiResponse(
        responseCode = "413",
        description = "The code is longer than allowed, the limit is in `maxLength`",
        content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class))
    )
    @ApiResponse(
        responseCode = "415",
        description = "The request is not application/json",
        content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class))
    )
    @ApiResponse(
        responseCode = "422",
        description = "The name, file name or source URL is invalid",
        content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class))
    )
    @ApiResponse(
        responseCode = "429",
        description = "Too many imports from this client, retry after the number of seconds in Retry-After",
        content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class))
    )
    public ResponseEntity<ImportResponse> create(@Valid @RequestBody CreateImportRequest request, HttpServletRequest httpRequest) {
        if (!rateLimiter.tryAcquire(httpRequest.getRemoteAddr())) {
            throw new ImportRateLimitExceededException(ImportRateLimiter.WINDOW);
        }
        PendingImport created = importService.create(mapper.toCommand(request));
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri().path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(toResponse(created));
    }

    @GetMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
        operationId = "getImport",
        summary = "Get a pending import",
        description = "Returns the metadata of an import that was not opened yet."
    )
    @ApiResponse(responseCode = "200", description = "The import is waiting to be opened")
    @ApiResponse(
        responseCode = "404",
        description = "No import with this id exists",
        content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class))
    )
    @ApiResponse(
        responseCode = "410",
        description = "The import expired or was already opened",
        content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class))
    )
    public ImportResponse get(@PathVariable String id) {
        return toResponse(importService.get(id));
    }

    private ImportResponse toResponse(PendingImport pendingImport) {
        return mapper.toImportResponse(pendingImport, frontendUrl + "/import/" + pendingImport.id());
    }
}
