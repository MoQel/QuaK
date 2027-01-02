package edu.kit.quak.infrastructure.config;

import edu.kit.quak.infrastructure.imports.config.ImportProperties;
import edu.kit.quak.infrastructure.imports.in.web.rest.ImportRestAdapter;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;

/**
 * Stateless security for the public API, in all profiles. The caller's session is never read, so there is
 * no authority a forged request could use and CSRF protection is not needed.
 */
@Configuration
public class PublicApiSecurityConfig {

    @Bean
    @SuppressWarnings("java:S4502")
    @Order(Ordered.HIGHEST_PRECEDENCE)
    public SecurityFilterChain publicApiSecurityFilterChain(HttpSecurity http, ImportProperties importProperties) throws Exception {
        CorsConfiguration cors = importCors(importProperties.allowedOrigins());
        return http
            .securityMatcher(ImportRestAdapter.PATH, ImportRestAdapter.PATH + "/**")
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .csrf(AbstractHttpConfigurer::disable)
            .cors(configurer -> configurer.configurationSource(request -> cors))
            .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
            .build();
    }

    private static CorsConfiguration importCors(List<String> allowedOrigins) {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOriginPatterns(allowedOrigins);
        configuration.setAllowedMethods(List.of("GET", "POST", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Content-Type", "Accept"));
        configuration.setExposedHeaders(List.of("Location", "Retry-After"));
        configuration.setAllowCredentials(false);
        configuration.setMaxAge(3600L);
        return configuration;
    }
}
