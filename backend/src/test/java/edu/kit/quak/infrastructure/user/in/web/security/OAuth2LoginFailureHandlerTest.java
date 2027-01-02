package edu.kit.quak.infrastructure.user.in.web.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.kit.quak.shared.tags.UnitTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;

@UnitTest
class OAuth2LoginFailureHandlerTest {

    private static final String FRONTEND_URL = "http://frontend";

    private final OAuth2LoginFailureHandler handler = new OAuth2LoginFailureHandler(FRONTEND_URL);

    @Test
    @DisplayName("a cancelled login returns to the login page of the frontend")
    void redirectsToLoginPage() throws Exception {
        assertEquals(FRONTEND_URL + "/login?error=login_failed", redirectFor(new MockHttpSession()));
    }

    @Test
    @DisplayName("a cancelled upgrade returns the guest to the home page and forgets the upgrade")
    void returnsGuestToHomePage() throws Exception {
        MockHttpSession session = new MockHttpSession();
        GuestUpgradeSession.remember(session, "guest-1");

        assertEquals(FRONTEND_URL + "/?guest_upgrade=failed", redirectFor(session));

        assertFalse(session.isInvalid());
        MockHttpServletRequest next = new MockHttpServletRequest();
        next.setSession(session);
        assertTrue(GuestUpgradeSession.take(next).isEmpty());
    }

    private String redirectFor(MockHttpSession session) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setSession(session);
        MockHttpServletResponse response = new MockHttpServletResponse();
        handler.onAuthenticationFailure(request, response, new OAuth2AuthenticationException("access_denied"));
        return response.getRedirectedUrl();
    }
}
