# Contributing to QuaK

QuaK is developed by the MoQel team. This guide describes the workflow and the checks a pull request has to pass, the setup is described in the [README](README.md).

## Workflow

1. Pick or create an issue with the matching [issue template](.github/ISSUE_TEMPLATE), add the relevant labels and assign yourself. Issues planned for a certain timeframe are organized in GitHub Projects.
2. Branch off `development` and name the branch `<type>/<issue>-<short-name>`, for example `docs/234-reproducible-guidelines`:

    | Type | Use it for |
    | --- | --- |
    | `feature` | New functionality |
    | `bugfix` | Bug fixes |
    | `refactor` | Code changes without new behavior |

3. Commit with the issue number as prefix, followed by a short imperative summary:

    ```text
    #184: Resolve Sonar maintainability findings in the backend
    ```

4. Open a pull request against `development` with the [pull request template](.github/PULL_REQUEST_TEMPLATE/pull_request_template.md). Give it a title in the same format as a commit message and reference the issue with `Closes #<issue>`.
5. Review your own pull request first, then request a review. Merging needs one approval and passing checks.
6. Merge with **Squash and merge**. The pull request title becomes the commit message in `development`. The head branch is deleted automatically.

Pushes do not deploy automatically, the deployment is managed outside this repository.

## Checks

The CI runs on every pull request and every push to `development` and `main`. Before you open a pull request, run the fast checks with one command:

```bash
npm run check
```

It runs the backend formatting check and tests, lint, package boundaries, the generated parser check, the type check and the frontend, package and extension tests. The table lists every check with its own command, for example to repeat a single one:

| Check | Workflow | Local command | In `npm run check` |
| --- | --- | --- | --- |
| Backend formatting | `CI` | `cd backend && ./gradlew spotlessCheck` (fix with `spotlessApply`) | yes |
| Backend tests | `CI` | `cd backend && ./gradlew test` | yes |
| Lint | `CI` | `npm run lint` | yes |
| Package boundaries | `CI` | `npm run lint:boundaries` | yes |
| Generated QASM parser is current | `CI` | `npm run check:generated` | yes |
| Types | `CI` | `npm run typecheck` | yes |
| Frontend, package and extension tests | `CI` | `npm run test:frontend && npm run test:packages && npm run test:extension` | yes |
| Extension package | `CI` | `npm run package:extension` | no |
| Extension integration tests | `CI` | `npm run test:extension:integration`, starts a real VS Code | no |
| Production image builds | `CI` | `docker build --build-arg SKIP_FRONTEND=false --file backend/Dockerfile .`, takes several minutes | no |
| API specification is current | `OpenAPI` | `cd backend && ./gradlew generateOpenApiDocs && git diff --exit-code docs/api/openapi.yaml` | no |
| Third-party licenses | `Licenses` | CI only, see [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md#third-party-licenses) | no |
| Code analysis with coverage | `SonarQube Cloud` | CI only | no |

Run the checks that are not in `npm run check` when your change touches that area, for example the API specification after API changes.

## Git hook

`npm ci` installs a Git hook that runs on every commit:

1. `spotlessApply` formats the backend. If it changes files, the commit stops so you can review and stage them.
2. `npm run lint:boundaries` checks the layer rules between `packages/`, `frontend/` and `vscode-extension/`.
3. `lint-staged` formats the staged TypeScript files with Prettier.

Everyone needs both toolchains for this: run `npm ci` once even if you only work on the backend, and have Java 21 installed even if you only work on the frontend. ESLint is not part of the hook, it runs in `npm run check` and in CI.

## Keeping generated files current

Some files are generated and have to be committed together with the change that affects them. The failing check names the command to run.

- `docs/api/openapi.yaml` after API changes: `cd backend && ./gradlew generateOpenApiDocs`
- `packages/qasm-transform/src/generated` after grammar changes: `npm run generate --workspace @quak/qasm-transform`
- `THIRD-PARTY-LICENSES.md` after dependency changes, see [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md#third-party-licenses)

Never resolve a merge conflict in a generated file by hand. Run the command again.

## Code style

- Backend: Spotless formats the Java code.
- Frontend, packages and extension: Prettier formats the code, ESLint checks it.
- Write tests for new behavior. Backend tests use JUnit, TypeScript tests use Vitest.

## Using an AI assistant

Contributions written with an AI assistant follow the same rules and are reviewed like any other. [AGENTS.md](AGENTS.md) gives assistants the conventions of this repository.
