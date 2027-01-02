package edu.kit.quak.infrastructure.imports.out.db.jpa.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.Length;

@Getter
@Setter
@Entity
@Table(name = "pending_import", indexes = @Index(name = "idx_pending_import_expires_at", columnList = "expiresAt"))
public class JpaPendingImport {

    @Id
    private String id;

    @Lob
    @Column(nullable = false, length = Length.LONG32)
    private String code;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String fileName;

    private String sourceName;

    @Column(length = 2048)
    private String sourceUrl;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant expiresAt;

    private Instant claimedAt;
}
