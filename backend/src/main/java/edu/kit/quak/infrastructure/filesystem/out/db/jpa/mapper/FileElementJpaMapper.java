package edu.kit.quak.infrastructure.filesystem.out.db.jpa.mapper;

import edu.kit.quak.core.filesystem.model.Directory;
import edu.kit.quak.core.filesystem.model.File;
import edu.kit.quak.core.filesystem.model.FileElement;
import edu.kit.quak.core.filesystem.model.Project;
import edu.kit.quak.infrastructure.filesystem.out.db.jpa.entity.JpaDirectory;
import edu.kit.quak.infrastructure.filesystem.out.db.jpa.entity.JpaFile;
import edu.kit.quak.infrastructure.filesystem.out.db.jpa.entity.JpaFileElement;
import edu.kit.quak.infrastructure.filesystem.out.db.jpa.entity.JpaProject;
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

    // Map polymorph FileElement<?>
    public JpaFileElement<?> toJpaEntity(FileElement<?> domain) {
        if (domain instanceof File f) {
            return fileMapper.toJpaEntity(f);
        } else if (domain instanceof Directory d) {
            return directoryMapper.toJpaEntity(d);
        } else if (domain instanceof Project p) {
            return projectMapper.toJpaEntity(p);
        }

        throw new IllegalStateException("Unknown FileElement subtype: " + domain.getClass());
    }

    public FileElement<?> toDomainEntity(JpaFileElement<?> jpa) {
        if (jpa instanceof JpaFile f) {
            return fileMapper.toDomainEntity(f);
        } else if (jpa instanceof JpaDirectory d) {
            return directoryMapper.toDomainEntity(d);
        } else if (jpa instanceof JpaProject p) {
            return projectMapper.toDomainEntity(p);
        }

        throw new IllegalStateException("Unknown JpaFileElement subtype: " + jpa.getClass());
    }

    // Map Set required for contents
    public Set<JpaFileElement<?>> toJpaSet(Set<FileElement<?>> domainSet) {
        if (domainSet == null) return null;
        return domainSet.stream().map(this::toJpaEntity).collect(Collectors.toSet());
    }

    public Set<FileElement<?>> toDomainSet(Set<JpaFileElement<?>> jpaSet) {
        if (jpaSet == null) return null;
        return jpaSet.stream().map(this::toDomainEntity).collect(Collectors.toSet());
    }
}
