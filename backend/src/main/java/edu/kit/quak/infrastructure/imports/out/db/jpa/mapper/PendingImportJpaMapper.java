package edu.kit.quak.infrastructure.imports.out.db.jpa.mapper;

import edu.kit.quak.core.imports.model.ImportSource;
import edu.kit.quak.core.imports.model.PendingImport;
import edu.kit.quak.infrastructure.imports.out.db.jpa.entity.JpaPendingImport;
import org.mapstruct.InheritConfiguration;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.MappingTarget;

/** MapStruct mapper between the PendingImport domain model and the flat JpaPendingImport entity. */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, imports = ImportSource.class)
public interface PendingImportJpaMapper {
    @Mapping(target = "source", expression = "java(new ImportSource(entity.getSourceName(), entity.getSourceUrl()))")
    @Mapping(target = "claim", ignore = true)
    PendingImport toDomain(JpaPendingImport entity);

    @Mapping(target = "sourceName", source = "source.name")
    @Mapping(target = "sourceUrl", source = "source.url")
    @Mapping(target = "version", ignore = true)
    JpaPendingImport toJpa(PendingImport pendingImport);

    @InheritConfiguration(name = "toJpa")
    void updateJpa(PendingImport pendingImport, @MappingTarget JpaPendingImport entity);
}
