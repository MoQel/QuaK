# QuaK IDE

[![License](https://img.shields.io/github/license/MoQel/QuaK)](LICENSE)
[![CI](https://img.shields.io/github/actions/workflow/status/MoQel/QuaK/test_and_build.yml?label=CI)](https://github.com/MoQel/QuaK/actions/workflows/test_and_build.yml)

## About

This repository contains the source code for the Quantum Kit (QuaK) Web IDE.

| Folder | Content |
| --- | --- |
| `backend/` | Spring Boot API and the language servers for the code editor |
| `frontend/` | Web IDE (React, Vite) |
| `packages/` | TypeScript packages shared by the frontend and the VS Code extension |
| `vscode-extension/` | VS Code extension for editing OpenQASM files with the circuit editor |

[AGENTS.md](AGENTS.md#repository-layout) describes the layout in more detail.

## Quick start

For a trusted, single-user installation you only need [Docker](https://docs.docker.com/get-docker/) with Docker Compose 2.24 or newer:

```bash
docker compose -f docker-compose.local.yaml up --build
```

Then open `http://localhost:8080`. QuaK opens the project dashboard without an OAuth login. Project data is persisted in the `local-db` Docker volume.

> [!WARNING]
> This setup has no login: anyone who can reach it acts as the local user.
> Do not expose it to a network, use the [production setup](#production) instead.

## Requirements

| Tool | Version | Needed for |
| --- | --- | --- |
| Docker Compose | 2.24 or newer | Quick start, database, production |
| Java | 21, see [`.java-version`](.java-version) | Backend development |
| Node.js | 22, see [`.nvmrc`](.nvmrc) | Frontend, packages and extension development |
| Python | 3.10 or newer | Local language servers only |
| Go | 1.24.4 or newer | Local language servers only |

## Development

Install the npm workspace dependencies once from the repository root. The frontend, the shared packages and the VS Code extension are linked from there:

```bash
npm ci
```

No OAuth credentials are needed for development, QuaK can run without a login.

All setups in this README use port `8080`, so only one of them can run at a time. Stop the others first, for example with `docker compose -f docker-compose.local.yaml down`.

### Standard setup

The database runs in Docker, the backend and the frontend run on your machine. Frontend changes are reloaded instantly, backend changes need a restart of step 2.

1. Start the database:

    ```bash
    docker compose -f docker-compose.dev.yaml up -d database
    ```

2. Start the backend without a login. It serves the API on port `8080` and accepts a debugger on port `5005`:

    ```bash
    npm run dev:backend:local
    ```

3. In a second terminal, start the frontend:

    ```bash
    npm run dev:frontend
    ```

4. Open `http://localhost:5173`. QuaK opens the project dashboard directly, every request is the same local user.

    To work with the login, start the backend with `npm run dev:backend` in step 2 instead. You can then sign in as a guest, or with Google or GitHub. Both providers need their credentials in `backend/.env` and a registered callback URL as described in [Production](#production), with `http://localhost:8080` as `<FRONTEND_URL>`. Guest accounts are deleted after two hours of inactivity.

The code editor's language servers are optional. Without them, the backend starts normally and logs that LSP support is disabled. To use them, follow [`backend/lsp/README.md`](backend/lsp/README.md) once.

### Frontend-only setup

If you only work on the frontend, the backend can run in Docker instead, with the language servers included. Backend changes then need a rebuild with `--build`.

```bash
docker compose -f docker-compose.dev.yaml up --build
```

In a second terminal, start the frontend with `npm run dev:frontend` and open `http://localhost:5173`.

Before opening a pull request, run `npm run check`. [CONTRIBUTING.md](CONTRIBUTING.md#checks) describes the checks and the workflow.

## Production

The production setup serves the frontend from the backend. Users sign in with Google or GitHub, or as a guest.

1. Create the environment files once:

    ```bash
    cp .env.prod.example .env.prod
    cp backend/.env.example backend/.env
    ```

2. In `.env.prod`, set a strong, unique `MARIADB_ROOT_PASSWORD` and the externally visible
    `FRONTEND_URL`. The URL must include its scheme and origin, without a trailing slash or path.

3. Register QuaK with Google, GitHub or both, and set the credentials in `backend/.env`:

    | Provider | Callback URL to register | Variables |
    | --- | --- | --- |
    | Google | `<FRONTEND_URL>/login/oauth2/code/google` | `OIDC_CLIENT_ID`, `OIDC_CLIENT_SECRET` |
    | GitHub | `<FRONTEND_URL>/login/oauth2/code/github` | `GITHUB_CLIENT_ID`, `GITHUB_CLIENT_SECRET` |

    Other providers are not supported. The `OIDC_*` variables belong to Google, which signs users in with OpenID Connect.

    > [!IMPORTANT]
    > Guest accounts are enabled by default: anyone can use QuaK without signing in, also without any provider configured. [`backend/README.md`](backend/README.md#guest-accounts) describes how to turn them off.

4. Start the application in the background:

    ```bash
    docker compose --env-file .env.prod -f docker-compose.prod.yaml up -d --build
    ```

    QuaK listens on port `8080`. Put a reverse proxy with TLS in front of it, so users reach it over HTTPS at `FRONTEND_URL`. The proxy has to pass the `X-Forwarded-*` headers, QuaK builds the callback URLs from them.

## Contributing

Please read [CONTRIBUTING.md](CONTRIBUTING.md). Contributions written with an AI assistant follow the conventions in [AGENTS.md](AGENTS.md).

## License

Copyright (c) 2025 MoQel

This project is available under the [MIT License](./LICENSE). The licenses of the third-party packages it ships are listed in [THIRD-PARTY-LICENSES.md](./THIRD-PARTY-LICENSES.md).
