package edu.kit.quak.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import edu.kit.quak.infrastructure.config.SinglePageApplicationConfig.FallbackToIndexResolver;
import edu.kit.quak.shared.tags.UnitTest;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;

@UnitTest
class SinglePageApplicationConfigTest {

    @TempDir
    Path staticDir;

    private final FallbackToIndexResolver resolver = new FallbackToIndexResolver();
    private Resource location;

    @BeforeEach
    void setUp() throws IOException {
        Files.writeString(staticDir.resolve("index.html"), "<html/>");
        Files.writeString(staticDir.resolve("app.js"), "");
        location = new FileSystemResource(staticDir + "/");
    }

    @Test
    void servesExistingFiles() throws IOException {
        assertThat(Objects.requireNonNull(resolver.getResource("app.js", location)).getFilename()).isEqualTo("app.js");
    }

    @ParameterizedTest
    @ValueSource(strings = { "login", "project/p-1", "does/not/exist" })
    void answersBrowserRoutesWithTheApplication(String route) throws IOException {
        assertThat(Objects.requireNonNull(resolver.getResource(route, location)).getFilename()).isEqualTo("index.html");
    }

    @ParameterizedTest
    @ValueSource(strings = { "api/unknown", "missing.js" })
    void leavesUnknownApiPathsAndFilesNotFound(String path) throws IOException {
        assertThat(resolver.getResource(path, location)).isNull();
    }

    @Test
    void findsNothingWithoutBundledFrontend() throws IOException {
        Files.delete(staticDir.resolve("index.html"));

        assertThat(resolver.getResource("does/not/exist", location)).isNull();
    }
}
