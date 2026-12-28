package edu.kit.quak.integration.imports;

import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.kit.quak.application.common.exceptions.ConcurrentUpdateException;
import edu.kit.quak.application.imports.ports.in.ImportServicePort;
import edu.kit.quak.application.imports.ports.out.PendingImportRepositoryPort;
import edu.kit.quak.core.imports.model.ImportSource;
import edu.kit.quak.core.imports.model.PendingImport;
import edu.kit.quak.shared.tags.IntegrationTest;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

@IntegrationTest
@SpringBootTest
@AutoConfigureMockMvc
class ImportApiIntegrationTest {

    private static final String FOREIGN_ORIGIN = "https://provideq.example.org";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PendingImportRepositoryPort repository;

    @Autowired
    private ImportServicePort importService;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private String body(String code) {
        return objectMapper
            .createObjectNode()
            .put("code", code)
            .put("name", "Bell")
            .set("source", objectMapper.createObjectNode().put("name", "ProvideQ").put("url", FOREIGN_ORIGIN + "/42"))
            .toString();
    }

    private static final String BELL = "OPENQASM 3.0;\ninclude \"stdgates.inc\";\nqubit[2] q;\nh q[0];\ncx q[0], q[1];\n";

    @Test
    void createAndGet_workWithoutAuthenticationOrCsrf() throws Exception {
        MvcResult result = mockMvc
            .perform(post("/api/v1/imports").contentType(MediaType.APPLICATION_JSON).content(body(BELL)))
            .andExpect(status().isCreated())
            .andExpect(header().string(HttpHeaders.LOCATION, startsWith("http://localhost/api/v1/imports/")))
            .andExpect(jsonPath("$.openUrl", startsWith("http://localhost:5173/import/")))
            .andExpect(jsonPath("$.name").value("Bell"))
            .andExpect(jsonPath("$.fileName").value("Bell.qasm"))
            .andExpect(jsonPath("$.source.name").value("ProvideQ"))
            .andReturn();

        JsonNode created = objectMapper.readTree(result.getResponse().getContentAsString());
        String id = created.get("id").asText();
        assertTrue(result.getResponse().getHeader(HttpHeaders.LOCATION).endsWith("/" + id));

        mockMvc
            .perform(get("/api/v1/imports/{id}", id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(id))
            .andExpect(jsonPath("$.openUrl", endsWith("/import/" + id)));
    }

    @Test
    void create_ignoresTheSessionOfTheCaller() throws Exception {
        SecurityContext signedIn = new SecurityContextImpl(new TestingAuthenticationToken("user", null, "ROLE_USER"));
        mockMvc
            .perform(
                post("/api/v1/imports")
                    .sessionAttr(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, signedIn)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body(BELL))
            )
            .andExpect(status().isCreated())
            .andExpect(unauthenticated());
    }

    @Test
    void create_setsNoCookies() throws Exception {
        mockMvc
            .perform(post("/api/v1/imports").contentType(MediaType.APPLICATION_JSON).content(body(BELL)))
            .andExpect(status().isCreated())
            .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));
    }

    @Test
    void create_codeThatIsNotValidOpenQasm_isAccepted() throws Exception {
        mockMvc
            .perform(post("/api/v1/imports").contentType(MediaType.APPLICATION_JSON).content(body("OPENQASM 3.0;\nqubit q\nh q;\n")))
            .andExpect(status().isCreated());
    }

    @Test
    void create_blankCode_returnsProblemDetails() throws Exception {
        mockMvc
            .perform(post("/api/v1/imports").contentType(MediaType.APPLICATION_JSON).content("{ \"code\": \" \" }"))
            .andExpect(status().isBadRequest())
            .andExpect(header().string(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_PROBLEM_JSON_VALUE));
    }

    @Test
    void create_missingCode_returnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/v1/imports").contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isBadRequest());
    }

    @Test
    void create_invalidSourceUrl_returnsUnprocessable() throws Exception {
        String request = """
            { "code": "qubit q;", "source": { "url": "javascript:alert(1)" } }
            """;
        mockMvc
            .perform(post("/api/v1/imports").contentType(MediaType.APPLICATION_JSON).content(request))
            .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void create_plainText_returnsUnsupportedMediaType() throws Exception {
        mockMvc
            .perform(post("/api/v1/imports").contentType(MediaType.TEXT_PLAIN).content(BELL))
            .andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void get_unknownId_returnsNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/imports/{id}", "does-not-exist")).andExpect(status().isNotFound());
    }

    @Test
    void get_expiredImport_returnsGoneAndCleanupDeletesIt() throws Exception {
        Instant past = Instant.now().minusSeconds(3600);
        repository.save(new PendingImport("expired-id", BELL, "Old", "old.qasm", ImportSource.UNKNOWN, past, past.plusSeconds(60), null));

        mockMvc.perform(get("/api/v1/imports/{id}", "expired-id")).andExpect(status().isGone());

        assertTrue(importService.deleteExpired() >= 1);
        assertTrue(repository.findById("expired-id").isEmpty());
    }

    @Test
    void save_staleClaim_isRejectedAsConcurrentUpdate() {
        Instant now = Instant.now();
        repository.save(new PendingImport("race-id", BELL, "Race", "race.qasm", ImportSource.UNKNOWN, now, now.plusSeconds(600), null));
        TransactionTemplate outer = new TransactionTemplate(transactionManager);
        TransactionTemplate inner = new TransactionTemplate(transactionManager);
        inner.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        assertThrows(ConcurrentUpdateException.class, () ->
            outer.executeWithoutResult(status -> {
                PendingImport loaded = repository.findById("race-id").orElseThrow();
                inner.executeWithoutResult(innerStatus -> repository.save(repository.findById("race-id").orElseThrow().claim(now)));
                repository.save(loaded.claim(now));
            })
        );
    }

    @Test
    void preflight_fromForeignOrigin_isAllowedWithoutCredentials() throws Exception {
        MvcResult result = mockMvc
            .perform(
                options("/api/v1/imports")
                    .header(HttpHeaders.ORIGIN, FOREIGN_ORIGIN)
                    .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                    .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "content-type")
            )
            .andExpect(status().isOk())
            .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, FOREIGN_ORIGIN))
            .andReturn();

        assertNull(result.getResponse().getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS));
    }

    @Test
    void privateApi_staysClosedToForeignOrigins() throws Exception {
        mockMvc
            .perform(
                options("/api/project").header(HttpHeaders.ORIGIN, FOREIGN_ORIGIN).header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
            )
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/project")).andExpect(status().isUnauthorized());
    }

    @Test
    void cleanup_deletesOnlyExpiredImports() throws Exception {
        MvcResult result = mockMvc
            .perform(post("/api/v1/imports").contentType(MediaType.APPLICATION_JSON).content(body("x q[0];")))
            .andExpect(status().isCreated())
            .andReturn();
        String id = objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText();
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);

        transaction.executeWithoutResult(tx -> repository.deleteExpiredBefore(Instant.now()));
        assertTrue(repository.findById(id).isPresent());

        transaction.executeWithoutResult(tx -> repository.deleteExpiredBefore(Instant.now().plus(Duration.ofDays(1))));
        assertTrue(repository.findById(id).isEmpty());
    }
}
