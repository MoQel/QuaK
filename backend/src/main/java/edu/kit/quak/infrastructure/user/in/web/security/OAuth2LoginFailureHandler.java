package edu.kit.quak.infrastructure.user.in.web.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;

/** Sends users back to the frontend when an OAuth2 login was cancelled or failed. */
@Slf4j
@RequiredArgsConstructor
public class OAuth2LoginFailureHandler implements AuthenticationFailureHandler {

    private final String frontendUrl;

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response, AuthenticationException exception)
        throws IOException {
        log.warn("OAuth2 login failed: {}", String.valueOf(exception.getMessage()).replaceAll("\\p{Cntrl}", " "));
        boolean guestUpgrade = GuestUpgradeSession.take(request).isPresent();
        response.sendRedirect(frontendUrl + (guestUpgrade ? "/?guest_upgrade=failed" : "/login?error=login_failed"));
    }
}
