package edu.kit.quak.infrastructure.config;

import edu.kit.quak.infrastructure.imports.config.ImportProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Passwordless security for a trusted, single-user local deployment.
 *
 * <p>Every request is authenticated as the seeded local user. Domain-level project ownership and
 * role checks remain active, so local mode exercises the same application services as production.
 * This profile must never be exposed to an untrusted network.
 */
@Configuration
@EnableMethodSecurity
@Profile("local")
public class LocalSecurityConfig {

    @Value("${app.frontend.url:http://localhost:8080}")
    private String frontendUrl;

    @Value("${app.local.username:admin}")
    private String localUsername;

    private final ImportProperties importProperties;

    public LocalSecurityConfig(ImportProperties importProperties) {
        this.importProperties = importProperties;
    }

    @Bean
    public SecurityFilterChain localSecurityFilterChain(HttpSecurity http) throws Exception {
        CsrfConfigurations.cookieCsrf(http)
            .cors(cors -> cors.configurationSource(localCorsConfigurationSource()))
            .addFilterBefore(new LocalAuthenticationFilter(localUsername), AnonymousAuthenticationFilter.class)
            .authorizeHttpRequests(auth -> auth.anyRequest().authenticated());

        return http.build();
    }

    @Bean
    public CorsConfigurationSource localCorsConfigurationSource() {
        return CorsConfigurations.allowingOrigins(importProperties.allowedOrigins(), frontendUrl);
    }

    private static class LocalAuthenticationFilter extends OncePerRequestFilter {

        private final String username;

        private LocalAuthenticationFilter(String username) {
            this.username = username;
        }

        @Override
        protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
        ) throws ServletException, IOException {
            if (SecurityContextHolder.getContext().getAuthentication() == null) {
                UsernamePasswordAuthenticationToken authentication = UsernamePasswordAuthenticationToken.authenticated(
                    username,
                    null,
                    List.of(new SimpleGrantedAuthority("ROLE_USER"), new SimpleGrantedAuthority("ROLE_ADMIN"))
                );
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }

            filterChain.doFilter(request, response);
        }
    }
}
