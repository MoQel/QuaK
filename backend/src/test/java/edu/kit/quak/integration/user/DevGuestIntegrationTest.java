package edu.kit.quak.integration.user;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.kit.quak.infrastructure.user.out.db.jpa.repository.SpringDataUserRepository;
import edu.kit.quak.shared.tags.IntegrationTest;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@IntegrationTest
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class DevGuestIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private SpringDataUserRepository userRepository;

    @Test
    void anonymousCallerCanSignInAsGuestAndStaysSignedIn() throws Exception {
        mockMvc
            .perform(get("/api/auth/user"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.authenticated").value(false))
            .andExpect(jsonPath("$.guestEnabled").value(true));

        MockHttpSession session = (MockHttpSession) mockMvc
            .perform(post("/api/auth/guest").with(csrf()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.authenticated").value(true))
            .andExpect(jsonPath("$.guest").value(true))
            .andReturn()
            .getRequest()
            .getSession(false);

        mockMvc
            .perform(get("/api/auth/user").session(session))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.authenticated").value(true))
            .andExpect(jsonPath("$.guest").value(true));

        mockMvc.perform(get("/api/me").session(session)).andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Guest"));
    }

    @Test
    void loggingOutDeletesTheGuest() throws Exception {
        MvcResult signIn = mockMvc.perform(post("/api/auth/guest").with(csrf())).andExpect(status().isOk()).andReturn();
        MockHttpSession session = (MockHttpSession) signIn.getRequest().getSession(false);
        UUID guestId = UUID.fromString(objectMapper.readTree(signIn.getResponse().getContentAsString()).path("userId").asText());

        mockMvc.perform(post("/api/auth/logout").session(session).with(csrf())).andExpect(status().isOk());

        assertTrue(userRepository.findById(guestId).isEmpty());
    }

    /** Browsers resend cached Basic credentials on cross-site requests, so the token is what stops forged ones. */
    @Test
    void basicAuthRequestsWithoutCsrfTokenAreRejected() throws Exception {
        mockMvc
            .perform(
                post("/api/project")
                    .with(httpBasic("admin", "admin"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.createObjectNode().put("name", "Forged").toString())
            )
            .andExpect(status().isForbidden());

        mockMvc
            .perform(
                post("/api/project")
                    .with(httpBasic("admin", "admin"))
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.createObjectNode().put("name", "With token").toString())
            )
            .andExpect(status().isCreated());
    }
}
