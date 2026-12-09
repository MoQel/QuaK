# QuaK Backend

## Spring profiles

The profile decides how users log in. The Compose files and `./gradlew bootRun` set it, so you only need it when you start the backend another way.

| Profile | Set by | Login |
| --- | --- | --- |
| `local` | `docker-compose.local.yaml`, `docker-compose.dev.yaml`, `./gradlew bootRun` | none, every request is the single local user |
| none | `docker-compose.prod.yaml` | OAuth or guest account |
| `dev` | `./gradlew generateOpenApiDocs` | OAuth, guest account, or HTTP Basic `admin` / `admin` for Swagger UI |

To start `bootRun` with another profile, pass it as a system property, for example `./gradlew bootRun -Dspring.profiles.active=dev`.

## Guest accounts

Visitors can try QuaK without signing in. Guest accounts are **enabled by default**, also in production. Set these variables in `backend/.env` to change that:

| Variable                 | Default | Description                                                                                                 |
| ------------------------ | ------- | ----------------------------------------------------------------------------------------------------------- |
| `GUEST_ENABLED`          | `true`  | Set to `false` to disable guest accounts.                                                                   |
| `GUEST_MAX_INACTIVITY`   | `PT2H`  | Inactivity after which a guest and its projects are deleted. Must exceed the session timeout of one hour.   |
| `GUEST_CLEANUP_INTERVAL` | `PT15M` | How often inactive guests are deleted.                                                                      |

Durations use the ISO-8601 format.

## Code Formatting and Style

This project uses **Spotless** for code formatting and **Checkstyle** for style enforcement.

### Commands

| Command                              | Description                                    |
|:-------------------------------------|:-----------------------------------------------|
| `./gradlew spotlessApply`            | Auto-format all Java code                      |
| `./gradlew spotlessCheck`            | Check if code is properly formatted            |

### Before Creating a Pull Request

The CI checks the formatting on every pull request and every push to `development` and `main`.

Before creating a PR, ensure your code is properly formatted:

```bash
cd backend
./gradlew spotlessApply
./gradlew spotlessCheck
```

If the PR pipeline fails due to formatting, run `./gradlew spotlessApply` locally, commit, and push again.

---

## API Documentation (OpenAPI)

The backend automatically provides an OpenAPI (Swagger) specification based on the Spring controllers.

### Keeping the spec current
The spec is committed at `docs/api/openapi.yaml`. The `OpenAPI / spec-up-to-date` check of the CI pipeline generates it again and fails if the committed file differs, so every change to the API has to come with an updated spec.

* **After changing endpoints, DTOs or `OpenApiConfig.java`:** regenerate the spec and commit it together with your change:
  ```bash
  cd backend
  ./gradlew generateOpenApiDocs
  ```
* **If the `OpenAPI / spec-up-to-date` check fails:** the job summary shows the difference. Run the command above and commit the result.
* **Merge conflicts in `docs/api/openapi.yaml`:** do not resolve them by hand. Resolve the conflicts in the code, run the command again, and commit the regenerated file.

### Configuration (`OpenApiConfig.java`)
The file `src/main/java/edu/kit/quak/infrastructure/config/OpenApiConfig.java` contains the global configuration for the API documentation.

**When do I need to edit this file?**
* **API Metadata:** Changing the API version, title, or main description.
* **Security:** Modifying authentication methods (e.g., updating dev mode credentials).
* **Tags:** When adding a new functional area to the API. Tags are used to group endpoints in the Swagger UI. If you create a new controller that doesn't fit into existing categories (Authentication, Projects, Files, etc.), you should add a new tag here.

---

## Testing Workflows

### 1. Test-Categories

We distinguish between two main types of tests, marked by custom annotations. Additional annotations may be added.

#### Unit Tests (`@UnitTest`)
* **Goal:** Testing business logic in isolation.
* **Properties:** Very fast, no Spring Context, no database, no I/O (except mocked/in-memory).
* **Scope:**
  * **Domain Models:** Pure Java JUnit tests.
  * **Services:** Mocking repository ports (via Mockito).
  * **Mapping:** Testing mapping and logic (via Mockito).

#### Integration Tests (`@IntegrationTest`)
* **Goal:** Testing the wiring and configuration.
* **Features:** Slower, boots up the complete Spring Context (`@SpringBootTest`).
* **Scope:**
  * Checking whether `application.properties` are loaded correctly.
  * Checking dependency injection (are all beans found?).
  * Security configuration (e.g., `@WithMockUser`).
  * Smoke tests for critical paths (controller -> service -> repository).
  * Adapter (In/Web): Slice tests with `@WebMvcTest` (mocking the service ports).
  * Adapter (Out/Jpa): Tests for persistence adapters using an in-memory H2 database.
        
    
---

### 2. Gradle Commands

The `build.gradle` is configured so that tests can be run selectively:

| Command                     | Description                                                    |
|:----------------------------|:---------------------------------------------------------------|
| `./gradlew unitTest`        | Runs **only** fast unit tests. (Default for local development) |
| `./gradlew integrationTest` | Runs **only** slower integration tests.                        |
| `./gradlew check`           | Performs **all** tests (unit + integration) and checks.        |

---