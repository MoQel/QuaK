package edu.kit.quak.integration.imports;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import edu.kit.quak.shared.tags.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@IntegrationTest
@SpringBootTest(properties = "app.import.rate-limit.per-minute=2")
@AutoConfigureMockMvc
class ImportRateLimitIntegrationTest {

    private static final String INVALID_JSON = "{";

    @Autowired
    private MockMvc mockMvc;

    private static RequestPostProcessor from(String address) {
        return request -> {
            request.setRemoteAddr(address);
            return request;
        };
    }

    @Test
    void create_countsRequestsBeforeTheirBodyIsRead() throws Exception {
        for (int i = 0; i < 2; i++) {
            mockMvc
                .perform(post("/api/v1/imports").with(from("192.0.2.1")).contentType(MediaType.APPLICATION_JSON).content(INVALID_JSON))
                .andExpect(status().isBadRequest());
        }

        mockMvc
            .perform(post("/api/v1/imports").with(from("192.0.2.1")).contentType(MediaType.APPLICATION_JSON).content(INVALID_JSON))
            .andExpect(status().isTooManyRequests())
            .andExpect(header().string(HttpHeaders.RETRY_AFTER, "60"))
            .andExpect(header().string(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_PROBLEM_JSON_VALUE));
        mockMvc
            .perform(post("/api/v1/imports").with(from("192.0.2.2")).contentType(MediaType.APPLICATION_JSON).content(INVALID_JSON))
            .andExpect(status().isBadRequest());
    }

    @Test
    void get_isNotLimited() throws Exception {
        for (int i = 0; i < 4; i++) {
            mockMvc.perform(get("/api/v1/imports/{id}", "unknown").with(from("192.0.2.3"))).andExpect(status().isNotFound());
        }
    }
}
