package edu.kit.quak.infrastructure.config;

import edu.kit.quak.application.user.ports.out.UserRepositoryPort;
import edu.kit.quak.core.user.model.User;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Creates the user that every request is authenticated as in the {@code local} profile.
 */
@Configuration
@Profile("local")
@Slf4j
public class LocalUserSeeder implements CommandLineRunner {

    private final UserRepositoryPort userRepository;
    private final String localUsername;

    public LocalUserSeeder(UserRepositoryPort userRepository, @Value("${app.local.username:admin}") String localUsername) {
        this.userRepository = userRepository;
        this.localUsername = localUsername;
    }

    @Override
    public void run(String... args) {
        String issuer = "local";
        String subject = localUsername;

        if (userRepository.findByIssuerAndSub(issuer, subject).isEmpty()) {
            log.info("Seeding trusted local user: {}/{}", issuer, subject);
            User localUser = new User();
            localUser.setIssuer(issuer);
            localUser.setSub(subject);
            localUser.setName("Developer Admin");
            localUser.setEmail("admin@quak.local");
            localUser.setEmailVerified(true);

            userRepository.save(localUser);
            log.info("Trusted local user seeded successfully.");
        } else {
            log.debug("Trusted local user already exists, skipping seeding.");
        }
    }
}
