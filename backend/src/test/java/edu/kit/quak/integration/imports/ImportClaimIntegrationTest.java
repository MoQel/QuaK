package edu.kit.quak.integration.imports;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.kit.quak.application.filesystem.ports.out.FileContentRepositoryPort;
import edu.kit.quak.infrastructure.user.out.db.jpa.entity.JpaUser;
import edu.kit.quak.infrastructure.user.out.db.jpa.repository.SpringDataUserRepository;
import edu.kit.quak.shared.tags.IntegrationTest;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.OidcLoginRequestPostProcessor;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
@SpringBootTest
@AutoConfigureMockMvc
class ImportClaimIntegrationTest {

    private static final String CODE = "OPENQASM 3.0;\nqubit q;\nh q;\n";
    private static final String SUB = "import-claim-sub";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private SpringDataUserRepository userRepository;

    @Autowired
    private FileContentRepositoryPort fileContentRepository;

    private OidcLoginRequestPostProcessor user() {
        return oidcLogin()
            .idToken(token -> token.claim("sub", SUB).claim("email", "import@example.com").claim("name", "Import User"))
            .clientRegistration(
                ClientRegistration.withRegistrationId("test")
                    .clientId("test-client-id")
                    .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                    .redirectUri("http://localhost/callback")
                    .authorizationUri("http://localhost/authorize")
                    .tokenUri("http://localhost/token")
                    .build()
            );
    }

    @BeforeEach
    void ensureUser() {
        if (userRepository.findByIssuerAndSub("test", SUB).isEmpty()) {
            JpaUser jpaUser = new JpaUser();
            jpaUser.setIssuer("test");
            jpaUser.setSub(SUB);
            jpaUser.setEmail("import@example.com");
            jpaUser.setName("Import User");
            userRepository.save(jpaUser);
        }
    }

    private String createImport(String name) throws Exception {
        String body = objectMapper.createObjectNode().put("code", CODE).put("name", name).toString();
        String response = mockMvc
            .perform(post("/api/v1/imports").contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
        return objectMapper.readTree(response).get("id").asText();
    }

    private JsonNode claim(String importId, String request) throws Exception {
        String response = mockMvc
            .perform(
                post("/api/imports/{id}/claim", importId).with(user()).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(request)
            )
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
        return objectMapper.readTree(response);
    }

    private int claimStatus(String importId, String request) throws Exception {
        return mockMvc
            .perform(
                post("/api/imports/{id}/claim", importId).with(user()).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(request)
            )
            .andReturn()
            .getResponse()
            .getStatus();
    }

    private static List<Integer> runInParallel(List<Callable<Integer>> claims) throws Exception {
        List<Integer> statuses = new ArrayList<>();
        try (ExecutorService executor = Executors.newFixedThreadPool(claims.size())) {
            for (Future<Integer> status : executor.invokeAll(claims)) {
                statuses.add(status.get());
            }
        }
        return statuses;
    }

    @Test
    void claim_intoNewThenExistingProject_storesCodeAndNumbersDuplicates() throws Exception {
        String firstImport = createImport("Claim test");
        JsonNode first = claim(firstImport, "{ \"target\": \"NEW_PROJECT\" }");
        String projectId = first.get("projectId").asText();
        assertEquals("Claim test.qasm", first.get("fileName").asText());
        assertEquals(
            CODE,
            new String(fileContentRepository.loadContent(first.get("fileId").asText()).orElseThrow(), StandardCharsets.UTF_8)
        );

        mockMvc
            .perform(get("/api/project/{id}", projectId).with(user()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Claim test"))
            .andExpect(jsonPath("$.contents.length()").value(1));

        String secondImport = createImport("Claim test");
        JsonNode second = claim(secondImport, "{ \"target\": \"EXISTING_PROJECT\", \"projectId\": \"" + projectId + "\" }");
        assertEquals(projectId, second.get("projectId").asText());
        assertEquals("Claim test (2).qasm", second.get("fileName").asText());

        String thirdImport = createImport("Claim test");
        JsonNode third = claim(thirdImport, "{ \"target\": \"NEW_PROJECT\" }");
        mockMvc
            .perform(get("/api/project/{id}", third.get("projectId").asText()).with(user()))
            .andExpect(jsonPath("$.name").value("Claim test (2)"));
    }

    @Test
    void claim_twice_returnsGone() throws Exception {
        String importId = createImport("Once");
        claim(importId, "{ \"target\": \"NEW_PROJECT\", \"projectName\": \"Once only\" }");

        mockMvc
            .perform(
                post("/api/imports/{id}/claim", importId)
                    .with(user())
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{ \"target\": \"NEW_PROJECT\" }")
            )
            .andExpect(status().isGone());
        mockMvc.perform(get("/api/v1/imports/{id}", importId)).andExpect(status().isGone());
    }

    @Test
    void claim_concurrently_succeedsOnlyOnce() throws Exception {
        String importId = createImport("Race");
        Callable<Integer> claim = () -> claimStatus(importId, "{ \"target\": \"NEW_PROJECT\" }");

        List<Integer> statuses = runInParallel(Collections.nCopies(4, claim));

        Collections.sort(statuses);
        assertEquals(List.of(201, 410, 410, 410), statuses);
    }

    @Test
    void claim_concurrentlyIntoTheSameProject_storesEveryFile() throws Exception {
        String projectId = claim(createImport("Shared target"), "{ \"target\": \"NEW_PROJECT\" }").get("projectId").asText();
        String request = "{ \"target\": \"EXISTING_PROJECT\", \"projectId\": \"" + projectId + "\" }";
        List<Callable<Integer>> claims = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            String importId = createImport("Parallel");
            claims.add(() -> claimStatus(importId, request));
        }

        assertEquals(List.of(201, 201, 201, 201), runInParallel(claims));

        mockMvc
            .perform(get("/api/project/{id}", projectId).with(user()))
            .andExpect(
                jsonPath(
                    "$.contents[*].name",
                    containsInAnyOrder("Shared target.qasm", "Parallel.qasm", "Parallel (2).qasm", "Parallel (3).qasm", "Parallel (4).qasm")
                )
            );
    }

    @Test
    void claim_withoutSignIn_isRejectedAndKeepsImport() throws Exception {
        String importId = createImport("Anonymous");

        mockMvc
            .perform(
                post("/api/imports/{id}/claim", importId)
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{ \"target\": \"NEW_PROJECT\" }")
            )
            .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/imports/{id}", importId)).andExpect(status().isOk());
    }

    @Test
    void claim_withoutCsrfToken_isForbidden() throws Exception {
        String importId = createImport("No token");

        mockMvc
            .perform(
                post("/api/imports/{id}/claim", importId)
                    .with(user())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{ \"target\": \"NEW_PROJECT\" }")
            )
            .andExpect(status().isForbidden());
    }

    @Test
    void claim_existingProjectWithoutId_isRejected() throws Exception {
        String importId = createImport("Missing id");

        mockMvc
            .perform(
                post("/api/imports/{id}/claim", importId)
                    .with(user())
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{ \"target\": \"EXISTING_PROJECT\" }")
            )
            .andExpect(status().isUnprocessableEntity());
        mockMvc.perform(get("/api/v1/imports/{id}", importId)).andExpect(status().isOk());
    }
}
