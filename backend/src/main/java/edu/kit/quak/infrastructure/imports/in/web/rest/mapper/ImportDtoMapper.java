package edu.kit.quak.infrastructure.imports.in.web.rest.mapper;

import edu.kit.quak.application.imports.ports.in.ClaimImportResult;
import edu.kit.quak.application.imports.ports.in.CreateImportCommand;
import edu.kit.quak.application.imports.ports.in.ImportTarget;
import edu.kit.quak.core.imports.model.PendingImport;
import edu.kit.quak.infrastructure.imports.in.web.rest.dto.ClaimImportRequest;
import edu.kit.quak.infrastructure.imports.in.web.rest.dto.ClaimImportResponse;
import edu.kit.quak.infrastructure.imports.in.web.rest.dto.CreateImportRequest;
import edu.kit.quak.infrastructure.imports.in.web.rest.dto.ImportResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

/** Mapper between the import REST DTOs and the application layer. */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface ImportDtoMapper {
    @Mapping(target = "sourceName", source = "source.name")
    @Mapping(target = "sourceUrl", source = "source.url")
    CreateImportCommand toCommand(CreateImportRequest request);

    @Mapping(target = "openUrl", source = "openUrl")
    ImportResponse toImportResponse(PendingImport pendingImport, String openUrl);

    ClaimImportResponse toClaimResponse(ClaimImportResult result);

    default ImportTarget toTarget(ClaimImportRequest request) {
        return switch (request.target()) {
            case NEW_PROJECT -> new ImportTarget.NewProject(request.projectName());
            case EXISTING_PROJECT -> new ImportTarget.ExistingProject(request.projectId());
        };
    }
}
