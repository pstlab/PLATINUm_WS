# Planner and acting REST requests

JSON write and goal requests require `Content-Type: application/json`.

- `POST /api/plan/domain/write`: `{"model":"DDL source text"}`
- `POST /api/plan/problem/write`: `{"problem":"PDL source text"}`

These save UTF-8 files named `domain.ddl` and `problem.pdl` in the planner working
folder and select them for subsequent synthesis. Each write replaces the corresponding
file. Configuration is shared by all clients.

`POST /api/plan/synthesis` takes no body and returns
`{"status":"ok","plan":{...}}`. Configure both inputs first.
`GET /api/plan/last` returns the plan directly, or 204 if none exists.

Acting configuration uses multipart uploads:
- `POST /api/act/model/upload`: file part `fileDdl`
- `POST /api/act/deployment/upload`: file part `mappingFile`

`POST /api/act/prepare` takes no body, loads the server's configured agent
configuration file, and starts the agent.
`POST /api/act/stop` takes no body and stops the agent.

`POST /api/act/goal` accepts, for example:

```json
{
  "goals": [
    {"component": "robot", "predicate": "move", "parameters": [], "start": [0, 100]}
  ],
  "facts": []
}
```

Use component and predicate names from your domain. Goals must be non-empty;
facts are optional. Each token requires component and predicate strings.
Optional parameters contain strings; optional start, end, and duration fields
contain two ordered 64-bit integer bounds.

Acting success responses contain `status` (the agent state) and `message`.
Errors contain `{"status":"error","message":"..."}`: 400 for invalid JSON/input,
409 for an unconfigured planner or an unavailable agent, 422 for planning
configuration/no-solution failures, and 500 for internal failures.

## Upload planning files

Send multipart form data with the following file parts:

```bash
curl -H 'Accept: application/json' -F 'fileDdl=@domain.ddl' http://localhost:8080/api/plan/domain/upload
curl -H 'Accept: application/json' -F 'filePdl=@problem.pdl' http://localhost:8080/api/plan/problem/upload
```

Each upload replaces the corresponding file in the planner working folder and
selects it for synthesis. Client filenames are ignored. A successful upload
returns HTTP 200, for example:

```json
{"status":"ok","message":"Domain uploaded and selected","filename":"domain.ddl","plannerReady":false}
```

`plannerReady` becomes true when both inputs are selected; it does not imply
that their DDL/PDL contents have been validated by the planner.
Missing or empty file parts return 400, unsupported request content types return
415, and storage failures return 500. Error responses contain `status: "error"`
and a `message`.

## Acting agent status

`GET /api/act/status` returns HTTP 200 with `Content-Type: application/json`:

```json
{"status":"OFFLINE","message":"Current acting agent status"}
```

The `status` field contains the current agent state, consistent with other acting
responses. An agent that has not been configured reports `OFFLINE`; this is a
successful status query.
