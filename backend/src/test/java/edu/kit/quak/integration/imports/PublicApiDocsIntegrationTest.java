package edu.kit.quak.integration.imports;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import edu.kit.quak.shared.tags.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
@SpringBootTest(properties = "springdoc.api-docs.path=/api-docs")
@AutoConfigureMockMvc
class PublicApiDocsIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void publicDocs_describeOnlyTheImportApiWithoutSignIn() throws Exception {
        mockMvc
            .perform(get("/api-docs/public"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.paths.keys()", containsInAnyOrder("/api/v1/imports", "/api/v1/imports/{id}")))
            .andExpect(jsonPath("$.tags[*].name", contains("Import")))
            .andExpect(jsonPath("$.security").doesNotExist())
            .andExpect(jsonPath("$.components.securitySchemes").doesNotExist())
            .andExpect(jsonPath("$.paths['/api/v1/imports'].post.responses['401']").doesNotExist());
    }

    @Test
    void internalDocs_leaveOutTheImportApi() throws Exception {
        mockMvc
            .perform(get("/api-docs/internal"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.paths.keys()", hasItem("/api/imports/{id}/claim")))
            .andExpect(jsonPath("$.paths.keys()", not(hasItem(startsWith("/api/v1/")))))
            .andExpect(jsonPath("$.tags[*].name", not(hasItem("Import"))))
            .andExpect(jsonPath("$.security").isNotEmpty());
    }
}
