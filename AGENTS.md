# AGENTS.md

Guidance for AI coding assistants. The contribution workflow is in [CONTRIBUTING.md](CONTRIBUTING.md), the setup in [README.md](README.md).

## Repository layout

- `backend/`: Spring Boot (Java) backend with Gradle. Hexagonal architecture, see [backend/ARCHITECTURE.md](backend/ARCHITECTURE.md). The code is split by layer first and by domain second, for example `backend/src/main/java/edu/kit/quak/core/user/`:
  - `core/<domain>/`: model and business rules
  - `application/<domain>/`: ports and services
  - `infrastructure/<domain>/`: web, persistence and other adapters

  `core/` and `application/` do not depend on `infrastructure/`.
- `frontend/`: React and Vite web IDE.
- `packages/`: shared TypeScript packages (`circuit-core`, `circuit-editor`, `qasm-transform`, `ui`).
- `vscode-extension/`: VS Code extension for OpenQASM files.
- `docs/`: development tooling, API specification, extension architecture.

The npm workspaces are installed and run from the repository root.

## Generated files

Never edit these files by hand. Regenerate them when their source changes and commit them with that change. After a merge conflict in one of them, run the command again instead of resolving the conflict.

| File | Regenerate after | Command |
| --- | --- | --- |
| `docs/api/openapi.yaml` | Changes to controllers, DTOs or `OpenApiConfig.java` | `cd backend && ./gradlew generateOpenApiDocs` |
| `packages/qasm-transform/src/generated/` | Changes to the ANTLR grammars in `backend/src/main/antlr/` | `npm run generate --workspace @quak/qasm-transform` |
| `THIRD-PARTY-LICENSES.md` | Dependency changes | Cannot be generated locally. The `Licenses` workflow builds it, see [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md#third-party-licenses). |

## Invariants

- Layer rules between `packages/`, `frontend/` and `vscode-extension/` are enforced by `npm run lint:boundaries`. Shared packages never import from `frontend/` or `vscode-extension/`.
- Java and Node.js versions are defined in `.java-version` and `.nvmrc`. Change them there, not in individual workflows or Dockerfiles.
- The `local` profile authenticates every request as one user. Do not weaken the localhost-only bindings in `docker-compose.local.yaml` and `docker-compose.dev.yaml`.
- Do not add or upgrade dependencies without asking. Every dependency has to pass the license check.

## Tests

| Area | Where tests go | Run a single test |
| --- | --- | --- |
| Backend | `backend/src/test/java/`, in the same package as the class under test. Integration tests go to `backend/src/test/java/edu/kit/quak/integration/`. Mark them with `@UnitTest` or `@IntegrationTest`. | `cd backend && ./gradlew test --tests '<fully qualified class name>'` |
| TypeScript | Next to the source file, as `<name>.test.ts` or `<name>.test.tsx` | `npx vitest run <path>` from the workspace folder, for example `frontend/` |

Add tests for new behavior.

## Before you finish

Run all fast checks from the repository root:

```bash
npm run check
```

It needs `npm ci` to have run and Java 21, because it includes the backend formatting check and tests. [CONTRIBUTING.md](CONTRIBUTING.md#checks) lists what it covers and the slower checks that CI runs in addition.

Regenerate the [generated files](#generated-files) your change affects. If a check or command cannot run, for example because a tool is missing, say so in your summary. Never report checks as passed that did not run.

## Conventions

- Branches: `<type>/<issue>-<short-name>`, with the types listed in [CONTRIBUTING.md](CONTRIBUTING.md#workflow). Commit messages and pull request titles: `#<issue>: Short imperative summary`.
- Do not commit, push or open pull requests unless asked.
- Formatting is not described here, the tools apply it: Spotless for Java, Prettier for TypeScript. The Git hook runs both on commit.
- Comments explain what the code cannot show. Do not narrate changes or restate the code.
- Keep `README.md`, `CONTRIBUTING.md` and this file correct when commands, setup or tooling change.
