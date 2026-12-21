package edu.kit.quak.infrastructure;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import edu.kit.quak.application.common.exceptions.ConcurrentUpdateException;
import edu.kit.quak.core.imports.exceptions.ImportTooLargeException;
import edu.kit.quak.infrastructure.imports.exceptions.ImportRateLimitExceededException;
import edu.kit.quak.shared.tags.UnitTest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@UnitTest
class GlobalExceptionHandlerTest {

    private final MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new ThrowingController())
        .setControllerAdvice(new GlobalExceptionHandler())
        .build();

    @RestController
    static class ThrowingController {

        @GetMapping("/api/missing")
        String missing() throws NoResourceFoundException {
            throw new NoResourceFoundException(HttpMethod.GET, "api/missing");
        }

        @GetMapping("/api/item/{id}")
        String item(@PathVariable UUID id) {
            return id.toString();
        }

        @GetMapping("/api/search")
        String search(@RequestParam String query) {
            return query;
        }

        @PostMapping("/api/item")
        String create(@Valid @RequestBody Item item) {
            return item.name();
        }

        @GetMapping("/api/too-large")
        String tooLarge() {
            throw new ImportTooLargeException(10);
        }

        @GetMapping("/api/too-many")
        String tooMany() {
            throw new ImportRateLimitExceededException(Duration.ofMinutes(1));
        }

        @GetMapping("/api/concurrent")
        String concurrent() {
            throw new ConcurrentUpdateException("Import", "id", null);
        }

        @GetMapping("/api/rejected")
        String rejected() {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown role: ADMIN");
        }

        @GetMapping("/api/broken")
        String broken() {
            throw new UnsupportedOperationException("boom");
        }
    }

    record Item(@NotBlank String name) {}

    @Test
    void tooLargeImport_reportsTheLimit() throws Exception {
        mockMvc.perform(get("/api/too-large")).andExpect(status().isPayloadTooLarge()).andExpect(jsonPath("$.maxLength").value(10));
    }

    @Test
    void rateLimitedImport_saysWhenToRetry() throws Exception {
        mockMvc.perform(get("/api/too-many")).andExpect(status().isTooManyRequests()).andExpect(header().string("Retry-After", "60"));
    }

    @Test
    void concurrentUpdate_isAConflict() throws Exception {
        mockMvc.perform(get("/api/concurrent")).andExpect(status().isConflict());
    }

    @Test
    void unknownPathIsNotFoundInsteadOfServerError() throws Exception {
        mockMvc.perform(get("/api/missing")).andExpect(status().isNotFound());
    }

    @Test
    void unsupportedMethodIsMethodNotAllowed() throws Exception {
        mockMvc.perform(post("/api/search")).andExpect(status().isMethodNotAllowed());
    }

    @Test
    void malformedPathVariableIsBadRequest() throws Exception {
        mockMvc.perform(get("/api/item/not-a-uuid")).andExpect(status().isBadRequest());
    }

    @Test
    void missingRequestParameterIsBadRequest() throws Exception {
        mockMvc.perform(get("/api/search")).andExpect(status().isBadRequest());
    }

    @Test
    void responseStatusExceptionKeepsItsStatusAndReason() throws Exception {
        mockMvc
            .perform(get("/api/rejected"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.detail").value("Unknown role: ADMIN"));
    }

    @Test
    void validationFailureListsTheOffendingFields() throws Exception {
        mockMvc
            .perform(post("/api/item").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.title").value("Invalid Request Content"))
            .andExpect(jsonPath("$.errors").value("name: must not be blank"));
    }

    @Test
    void unreadableBodyIsBadRequest() throws Exception {
        mockMvc
            .perform(post("/api/item").contentType(MediaType.APPLICATION_JSON).content("[]"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.title").value("Bad Request"));
    }

    @Test
    void unexpectedExceptionIsInternalServerError() throws Exception {
        mockMvc
            .perform(get("/api/broken"))
            .andExpect(status().isInternalServerError())
            .andExpect(jsonPath("$.detail").value("An unexpected error occurred."));
    }
}
