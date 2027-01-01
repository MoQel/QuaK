package edu.kit.quak.infrastructure.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI / Swagger configuration for the QuaK API documentation. This class
 * configures the API
 * metadata displayed in Swagger UI.
 */
@Configuration
public class OpenApiConfig {

    @Value("${server.port:8080}")
    private String serverPort;

    @Bean
    public OpenAPI quakOpenAPI() {
        return new OpenAPI()
            .info(
                new Info()
                    .title("QuaK API")
                    .description(
                        """
                        RESTful API for the QuaK application - A quantum computing project management platform.

                        ## Authentication

                        Requests use the session cookie. Sign in with Google or GitHub, or as a guest with `POST /api/auth/guest`.
                        With the `local` profile, every request is authenticated as the local user.

                        Changing requests also need the value of the `XSRF-TOKEN` cookie in the `X-XSRF-TOKEN` header.
                        """
                    )
                    .version("0.0.1-SNAPSHOT")
                    .contact(new Contact().name("QuaK Development Team").email("quak@kit.edu"))
                    .license(new License().name("MIT License").url("https://opensource.org/licenses/MIT"))
            )
            .servers(List.of(new Server().url("http://localhost:" + serverPort).description("Local Development Server")))
            .components(
                new Components().addSecuritySchemes(
                    "session",
                    new SecurityScheme().type(SecurityScheme.Type.APIKEY).in(SecurityScheme.In.COOKIE).name("JSESSIONID")
                )
            )
            .addSecurityItem(new SecurityRequirement().addList("session"))
            .tags(
                List.of(
                    new Tag().name("Authentication").description("Authentication and user session management" + " endpoints"),
                    new Tag().name("Users").description("Current user and user lookup endpoints"),
                    new Tag().name("Projects").description("Project management operations"),
                    new Tag().name("Project Roles").description("Project role management operations"),
                    new Tag().name("Directories").description("Directory management operations"),
                    new Tag().name("Files").description("File management operations"),
                    new Tag().name("Operation Definitions").description("Definitions of quantum operations"),
                    new Tag().name("Circuit").description("Controls operations on a quantum circuit"),
                    new Tag().name("Editor State").description("Editor state of a project")
                )
            );
    }
}
