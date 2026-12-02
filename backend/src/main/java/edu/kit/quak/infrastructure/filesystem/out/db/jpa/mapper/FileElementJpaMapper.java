package edu.kit.quak.infrastructure.filesystem.out.db.jpa.mapper;

import edu.kit.quak.core.filesystem.model.Directory;
import edu.kit.quak.core.filesystem.model.File;
import edu.kit.quak.core.filesystem.model.FileElement;
import edu.kit.quak.core.filesystem.model.Project;
import edu.kit.quak.infrastructure.filesystem.out.db.jpa.entity.JpaDirectory;
import edu.kit.quak.infrastructure.filesystem.out.db.jpa.entity.JpaFile;
import edu.kit.quak.infrastructure.filesystem.out.db.jpa.entity.JpaFileElement;
import edu.kit.quak.infrastructure.filesystem.out.db.jpa.entity.JpaProject;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

@Component
public class FileElementJpaMapper {

    private final FileJpaMapper fileMapper;
    private final DirectoryJpaMapper directoryMapper;
    private final ProjectJpaMapper projectMapper;

    public FileElementJpaMapper(
        @Lazy FileJpaMapper fileMapper,
        @Lazy DirectoryJpaMapper directoryMapper,
        @Lazy ProjectJpaMapper projectMapper
    ) {
        this.fileMapper = fileMapper;
        this.directoryMapper = directoryMapper;
        this.projectMapper = projectMapper;
    }

    public JpaFileElement toJpaEntity(FileElement domain) {
        return switch (domain) {
            case File f -> fileMapper.toJpaEntity(f);
            case Directory d -> directoryMapper.toJpaEntity(d);
            case Project p -> projectMapper.toJpaEntity(p);
            default -> throw new IllegalStateException("Unknown FileElement subtype: " + domain.getClass());
        };
    }

    public FileElement toDomainEntity(JpaFileElement jpa) {
        return switch (jpa) {
            case JpaFile f -> fileMapper.toDomainEntity(f);
            case JpaDirectory d -> directoryMapper.toDomainEntity(d);
            case JpaProject p -> projectMapper.toDomainEntity(p);
            default -> throw new IllegalStateException("Unknown JpaFileElement subtype: " + jpa.getClass());
        };
    }

    public Set<JpaFileElement> toJpaSet(Set<FileElement> domainSet) {
        if (domainSet == null) return new HashSet<>();
        return domainSet.stream().map(this::toJpaEntity).collect(Collectors.toSet());
    }

    public Set<FileElement> toDomainSet(Set<JpaFileElement> jpaSet) {
        if (jpaSet == null) return new HashSet<>();
        return jpaSet.stream().map(this::toDomainEntity).collect(Collectors.toSet());
    }
}
