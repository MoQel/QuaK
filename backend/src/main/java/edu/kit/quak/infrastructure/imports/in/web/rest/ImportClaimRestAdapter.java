package edu.kit.quak.infrastructure.imports.in.web.rest;

import edu.kit.quak.application.imports.ports.in.ClaimImportResult;
import edu.kit.quak.application.imports.ports.in.ImportServicePort;
import edu.kit.quak.application.user.ports.in.UserServicePort;
import edu.kit.quak.core.user.model.User;
import edu.kit.quak.infrastructure.imports.in.web.rest.dto.ClaimImportRequest;
import edu.kit.quak.infrastructure.imports.in.web.rest.dto.ClaimImportResponse;
import edu.kit.quak.infrastructure.imports.in.web.rest.mapper.ImportDtoMapper;
import edu.kit.quak.infrastructure.user.in.web.rest.mapper.AuthenticationMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Lets the signed-in user add a pending import to one of their projects. Used by the QuaK frontend. */
@RestController
@RequestMapping("/api/imports")
@Tag(name = "Projects")
public class ImportClaimRestAdapter {

    private final ImportServicePort importService;
    private final UserServicePort userService;
    private final AuthenticationMapper authMapper;
    private final ImportDtoMapper mapper;

    public ImportClaimRestAdapter(
        ImportServicePort importService,
        UserServicePort userService,
        AuthenticationMapper authMapper,
        ImportDtoMapper mapper
    ) {
        this.importService = importService;
        this.userService = userService;
        this.authMapper = authMapper;
        this.mapper = mapper;
    }

    @PostMapping("/{id}/claim")
    @PreAuthorize("isAuthenticated()")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
        operationId = "claimImport",
        summary = "Add a pending import to a project",
        description = "Saves the code as a file in a new or an existing project of the signed-in user. " +
            "The import cannot be claimed again afterwards. Existing names get a numbered suffix."
    )
    public ClaimImportResponse claim(
        @PathVariable String id,
        @Valid @RequestBody ClaimImportRequest request,
        Authentication authentication
    ) {
        User user = userService.getAuthenticatedUser(authMapper.toDomain(authentication));
        ClaimImportResult result = importService.claim(id, mapper.toTarget(request), user);
        return mapper.toClaimResponse(result);
    }
}
