package edu.kit.quak.infrastructure.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.lang.NonNull;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.web.filter.OncePerRequestFilter;

/** CSRF settings shared by the security profiles that serve the web frontend. */
final class CsrfConfigurations {

    private CsrfConfigurations() {}

    /**
     * Double-submit cookie: the frontend reads the {@code XSRF-TOKEN} cookie and sends it back as
     * the {@code X-XSRF-TOKEN} header on every request. The public import API is exempt, because it
     * uses no session.
     */
    static HttpSecurity cookieCsrf(HttpSecurity http) throws Exception {
        return http
            .csrf(csrf ->
                csrf
                    .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                    .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
                    .ignoringRequestMatchers(PublicApiPaths.importPatterns())
            )
            .addFilterAfter(new CsrfCookieFilter(), BasicAuthenticationFilter.class);
    }

    /** Loads the deferred token on every request, so the cookie is set before the first unsafe request. */
    private static class CsrfCookieFilter extends OncePerRequestFilter {

        @Override
        protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
        ) throws ServletException, IOException {
            CsrfToken csrfToken = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
            if (csrfToken != null) {
                csrfToken.getToken();
            }
            filterChain.doFilter(request, response);
        }
    }
}
