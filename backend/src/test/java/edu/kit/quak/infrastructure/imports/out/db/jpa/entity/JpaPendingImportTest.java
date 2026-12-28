package edu.kit.quak.infrastructure.imports.out.db.jpa.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import edu.kit.quak.shared.tags.UnitTest;
import org.hibernate.boot.Metadata;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.hibernate.dialect.MariaDBDialect;
import org.hibernate.mapping.Column;
import org.junit.jupiter.api.Test;

@UnitTest
class JpaPendingImportTest {

    /** The other tests run on H2, which does not limit the column. */
    @Test
    void code_isNotLimitedTo255BytesOnMariaDb() {
        try (
            StandardServiceRegistry registry = new StandardServiceRegistryBuilder()
                .applySetting("hibernate.dialect", MariaDBDialect.class.getName())
                .applySetting("hibernate.boot.allow_jdbc_metadata_access", "false")
                .build()
        ) {
            Metadata metadata = new MetadataSources(registry).addAnnotatedClass(JpaPendingImport.class).buildMetadata();
            Column code = (Column) metadata.getEntityBinding(JpaPendingImport.class.getName()).getProperty("code").getColumns().getFirst();

            assertEquals("longtext", code.getSqlType(metadata));
        }
    }
}
