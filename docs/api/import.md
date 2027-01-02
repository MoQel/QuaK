# Opening OpenQASM code in QuaK

External applications can hand OpenQASM code to QuaK so that their users continue working on it in the circuit editor. The import API is public, versioned under `/api/v1` and needs no account or API key.

## Try it

Every QuaK instance serves its own API reference, no tools or code needed:

1. Open `https://<quak-instance>/swagger-ui/index.html#/Import/createImport`. For a local QuaK that is <http://localhost:8080/swagger-ui/index.html#/Import/createImport>.
2. Press **Execute**. The request is already filled with an example.
3. Open the `openUrl` from the response in a new tab.

The reference describes every field, limit and error. To generate a client, use the OpenAPI specification at `https://<quak-instance>/api-docs/public`.

Swagger UI also offers the definition `internal`. It serves the QuaK frontend, requires a signed-in user for project data and can change at any time.

## How it works

The handover takes two steps: your application sends the code, then the user's browser opens it.

```mermaid
sequenceDiagram
    actor User
    participant App as Your application
    participant API as QuaK API
    participant SPA as QuaK in the browser

    User->>App: Clicks "Open in QuaK"
    App->>API: POST /api/v1/imports { code }
    API-->>App: 201 { openUrl, expiresAt }
    App->>SPA: Opens openUrl in a new tab
    SPA->>API: Checks who is signed in
    SPA->>API: Adds the code to a project
    SPA-->>User: Shows the circuit
```

1. **Send the code.** `POST /api/v1/imports` stores the code for 30 minutes. QuaK does not check it against the OpenQASM grammar.
2. **Open `openUrl`.** Navigate the user's browser to the returned URL. QuaK shows the file name and the source, and lets the user add the file to a new or an existing project. Your `name` is only a suggestion the user can change, the `fileName` is fixed. Names that are already taken get a number, for example `bell (2).qasm`. Users who are not signed in continue as a guest without any login, or sign in first and come back to the import. If an operator disabled guest accounts, users have to sign in.

Each import can be added to a project once. After that or after the link expired `GET /api/v1/imports/{id}` answers `410 Gone`, and `404 Not Found` once QuaK has deleted the expired import.

Anyone who knows `openUrl` can open the import, so pass it only to the user it belongs to.

## Sending the code

```bash
curl -i https://quak.example.org/api/v1/imports \
  -H 'Content-Type: application/json' \
  -d '{
    "code": "OPENQASM 3.0;\ninclude \"stdgates.inc\";\nqubit[2] q;\nh q[0];\ncx q[0], q[1];\n",
    "name": "Bell state",
    "fileName": "bell.qasm",
    "source": { "name": "ProvideQ", "url": "https://provideq.example.org/solve/42" }
  }'
```

Only `code` is required. A successful call answers `201 Created`:

```json
{
    "id": "Zk3J9qT2x0bVv7mY1sQe8w",
    "openUrl": "https://quak.example.org/import/Zk3J9qT2x0bVv7mY1sQe8w",
    "expiresAt": "2026-11-18T15:30:00Z",
    "name": "Bell state",
    "fileName": "bell.qasm",
    "source": { "name": "ProvideQ", "url": "https://provideq.example.org/solve/42" }
}
```

## Opening the code from a web page

Browsers block pop-ups that are not opened directly by a click. Open the tab synchronously in the click handler and point it at `openUrl` once the request returns:

```js
async function openInQuak(code, name) {
    const tab = window.open('about:blank', '_blank');
    if (!tab) throw new Error('Allow pop-ups to open the code in QuaK.');
    try {
        const response = await fetch('https://quak.example.org/api/v1/imports', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ code, name, source: { name: 'ProvideQ', url: location.href } }),
        });
        const body = await response.json();
        if (!response.ok) throw new Error(body.detail);
        tab.opener = null;
        tab.location = body.openUrl;
    } catch (error) {
        tab.close();
        throw error;
    }
}
```

Do not send credentials (`credentials: 'include'`). The endpoint does not use them and its CORS policy rejects them.

## Sending the code from a server

Your server can send the request as well and hand `openUrl` to the browser. The rate limit counts per client address, so all your users then share the limit of your server. Ask the operator of the QuaK instance to raise it if needed.

## Errors

Errors use [RFC 9457 Problem Details](https://www.rfc-editor.org/rfc/rfc9457). `detail` holds a message you can show to your user. After `429 Too Many Requests`, wait the seconds given in the `Retry-After` header.

## Operating QuaK

The import API is always on. These variables in `backend/.env` tune it:

| Variable                       | Default  | Description                                                                               |
| ------------------------------ | -------- | ----------------------------------------------------------------------------------------- |
| `IMPORT_ALLOWED_ORIGINS`       | `*`      | Comma-separated origins allowed to call the API from a browser, e.g. `https://*.kit.edu`. |
| `IMPORT_TTL`                   | `PT30M`  | How long an import can be claimed.                                                        |
| `IMPORT_CLEANUP_INTERVAL`      | `PT10M`  | How often expired imports are deleted.                                                    |
| `IMPORT_MAX_CODE_LENGTH`       | `262144` | Maximum length of `code` in characters.                                                   |
| `IMPORT_RATE_LIMIT_PER_MINUTE` | `30`     | Imports one client address may create per minute. `0` disables the limit.                 |

Durations use the ISO-8601 format. The rate limit uses the client address Tomcat reports, so a reverse proxy in front of QuaK must forward it in `X-Forwarded-For`. The limit is kept per backend instance.
