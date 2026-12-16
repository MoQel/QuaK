package edu.kit.quak.infrastructure.imports.config;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Settings of the public import API, bound from {@code app.import.*}. */
@ConfigurationProperties(prefix = "app.import")
public record ImportProperties(
    @DefaultValue("PT30M") Duration ttl,
    @DefaultValue("PT10M") Duration cleanupInterval,
    @DefaultValue("262144") int maxCodeLength,
    @DefaultValue RateLimit rateLimit,
    @DefaultValue("*") List<String> allowedOrigins
) {
    /** A limit of 0 disables rate limiting. */
    public record RateLimit(@DefaultValue("30") int perMinute) {}
}
