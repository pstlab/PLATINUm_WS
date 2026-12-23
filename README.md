# PLATINUm Web Application

PLATINUm-WS exposes timeline-based planning and acting through a Spring Boot web interface and REST API. Operators can select or author a domain, generate a plan for a problem, run an acting agent, monitor command execution over MQTT, and analyze persistent session reports.

## Pages and workflow

| Page | Purpose |
| --- | --- |
| **Home** (`/`) | Application guide, REST reference, request examples, and execution semantics. |
| **Model setup** (`/configure`) | Select a predefined scenario, upload DDL/PDL files, or edit and submit each input. On desktop, scenario selection and uploads are on the left and the editors are on the right; these stack vertically on smaller screens. |
| **Planning** (`/plan`) | Edit a working copy of the selected PDL and generate a plan with the selected domain. The read-only DDL appears below the editor, and the timeline appears above the plan JSON on the right. |
| **Acting** (`/acting`) | Set up/start/stop the agent, submit goals, inspect current/last execution and its plan, monitor MQTT dispatch and feedback, and publish manual test feedback. |
| **Analytics** (`/analytics`) | Browse persistent reports, compare measurements, inspect session events, and export CSV or JSON. |

`/write` redirects to the editor section of Model setup. Mixed is hidden from navigation; its existing route remains available.

### One selected domain for Planning and Acting

Model setup selects a DDL domain and, for offline planning, a PDL problem. Writing or uploading one input selects that input; choosing a predefined scenario selects both. **Use DDL/PDL for planning** saves and selects server inputs; **Download** saves a local file. Editor drafts live in browser local storage and do not automatically reflect uploaded files or a selected scenario.

Acting uses the **last selected domain from Model setup**, including selections made through the planning API. Setup copies that domain to `active-model.ddl` in the agent working folder and generates `active-agent.properties` from the configured agent properties, overriding its `model` path. Planner, executive, and platform configuration remain based on the configured agent properties. No separate DDL upload is needed on the Acting page.

The Acting page shows the selected and loaded domain and whether another setup is required. After editing/uploading/selecting a new domain, **Stop → Setup → Start** to load it into the agent. Changes do not silently replace the running model. After an application restart, select the domain again. Saved model files remain on disk, and persisted session reports remain available in Analytics. The live Acting dashboard keeps its recent state in memory.

The PDL used for Planning is **not automatically sent as an acting goal**. Submit the desired goals/facts as JSON after the agent is ready. Agent Setup/Start buttons are separate; the REST `/api/act/prepare` endpoint performs both operations.

### Execution monitoring

The left side of Acting contains the agent state, current execution goal (or last execution result), its compact plan, lifecycle controls, goal editor, and deployment mapping upload. The right side has an expanded broker-information panel aligned with the manual-feedback panel. Below them, dispatch and feedback feeds show newest messages first, with highlighted latest JSON.

The compact execution plan comes from the **active goal's own plan**, using the same JSON mapping as the planning API. It does not substitute the unrelated last offline plan. Bars show earliest start plus minimum duration in model time; they are not token-completion indicators.

**Completed successfully** means the executive returned a successful execution result. The terminal result remains visible after the agent returns to idle and is retained after Stop until a new setup replaces the agent. Interruption, abort, and replanning outcomes are distinguished. An empty feedback queue alone does not establish completion: more tokens may be scheduled later, and some internal tokens are never dispatched through MQTT.

Observed dispatch/feedback counts describe only the recent monitor history. They can be incomplete after connection gaps or history eviction; executive status is authoritative for completion.

### MQTT and manual feedback

The monitor uses a dedicated server-side MQTT client with the existing broker settings. Credentials stay on the server. It subscribes while viewers poll the Acting page and disconnects after 60 seconds without viewers. Connections retry automatically. Histories hold at most 100 messages per topic; oversized payloads are truncated for display.

The current version assumes **one exact dispatch/feedback topic pair and one outstanding command**. Configure these properties to match the deployment XML:

```properties
service.acting.monitor.dispatch-topic=planner/triffid/robot/dispatch
service.acting.monitor.feedback-topic=planner/triffid/robot/feedback
```

The page shows the configured broker hostname/IP, port, transport, and topics. It does not resolve a hostname to a separate IP address. Multiple topic pairs are not supported by this monitor yet.

Manual feedback targets the latest unanswered live command and displays its component, predicate, parameters, and command ID. The executive feedback format is:

```json
{"tokenId": 123, "code": 0}
```

Codes: `0` success, `1` failure, `2` interrupted. Use the command's top-level `tokenId`, not its nested execution-token ID. The server derives this identifier from the pending dispatch; the browser sends its monitor sequence and chosen code. Retained commands are history only. Stale, answered, disconnected, or non-executing requests are rejected. Feedback is published with QoS 1 and `retain=false`; duplicate delivery is possible with MQTT QoS 1.

This is real feedback to the executive, intended for testing. Publication success confirms broker delivery, not executive processing. If delivery is unconfirmed, inspect the received feedback before retrying; the UI does not automatically retry publication.

## REST API

Default base URL: `http://localhost:8181/api`. Adapt the host, port, and context path to your deployment. JSON writes use `Content-Type: application/json`; uploads use multipart form data. Configured file and total request limits are 10 MB.

| Method | Path (after `/api`) | Input / response |
| --- | --- | --- |
| GET | `/plan/domain/list` | Domain-library filenames. |
| GET | `/plan/problem/list` | Problem-library filenames. |
| POST | `/plan/domain/write` | `{"model":"DDL text"}`; save and select domain. |
| POST | `/plan/problem/write` | `{"problem":"PDL text"}`; save and select problem. |
| POST | `/plan/domain/upload` | Multipart `fileDdl`; save/select domain. |
| POST | `/plan/problem/upload` | Multipart `filePdl`; save/select problem. |
| POST | `/plan/synthesis` | No body; returns `{"status":"ok","plan":{...}}`. |
| GET | `/plan/last` | Last offline plan object, or `204` if none exists. |
| GET | `/act/status` | Agent `status` and `message`. |
| POST | `/act/model/upload` | Compatibility multipart `fileDdl`; saves `model.ddl` and selects the shared domain. Requires subsequent setup. |
| POST | `/act/deployment/upload` | Multipart `mappingFile`; saves `mqtt_middleware.xml`. |
| POST | `/act/prepare` | Set up from selected domain and start agent. |
| POST | `/act/goal` | Buffer JSON goals/facts when READY or RUNNING. |
| POST | `/act/stop` | Stop agent and release resources. |
| GET | `/act/monitor` | State, selected/loaded model, current goal and plan, last outcome, broker address, histories and pending command. Keeps monitor subscription active. |
| POST | `/act/monitor/feedback` | `{"sequence":12,"code":0}` from the pending monitor entry; publishes feedback for that command while EXECUTING. |

Goal requests require a non-empty `goals` array and may include `facts`. Each token requires `component` and `predicate` strings. Optional `parameters` is an array of strings; optional `start`, `end`, and `duration` are ordered pairs of 64-bit integer bounds. Names and parameters must match the selected domain.

Controller-handled errors generally contain `status`/`message`; monitor errors contain `message`. Common HTTP statuses: `400` invalid input, `409` unavailable scenario/agent/dispatch state, `415` unsupported content type, `422` synthesis failure, `500` server failure, and `502` unconfirmed manual-feedback delivery. Check HTTP status before interpreting the payload. Storage success does not validate domain semantics or guarantee a solution.

Example planning sequence:

```sh
BASE=http://localhost:8181/api
curl -f -F 'fileDdl=@domain.ddl' "$BASE/plan/domain/upload"
curl -f -F 'filePdl=@problem.pdl' "$BASE/plan/problem/upload"
curl -f -X POST "$BASE/plan/synthesis"
curl -i "$BASE/plan/last"
```

For acting, reuse that selected domain:

```sh
curl -f -F 'mappingFile=@mqtt_middleware.xml' "$BASE/act/deployment/upload"
curl -f -X POST "$BASE/act/prepare"
curl -f "$BASE/act/status"
# Once READY or RUNNING, submit a model-specific goal.json:
curl -f -H 'Content-Type: application/json' --data-binary @goal.json "$BASE/act/goal"
curl -f "$BASE/act/monitor"
# Stop when required:
curl -f -X POST "$BASE/act/stop"
```

## Build and configuration

The Spring Boot project is under `ws/`. Use Java 17+ and Maven (or the included Maven wrapper). The project depends on the PLATINUm `3.0.0-SNAPSHOT` artifact: make it available in your local Maven repository or configure access to the repository declared in `pom.xml`. A newer snapshot referenced by repository metadata must be available before an offline build can resolve it.

```sh
cd ws
mvn test
mvn package -DskipTests
java -jar target/ws-0.0.1-SNAPSHOT.jar
```

Configure `ws/src/main/resources/application.properties` or Spring Boot external configuration before deployment:

- `server.port`: default `8181`.
- `application.home`: absolute runtime data directory, ending in `/` for the existing path configuration.
- `service.planner.working`, `.config.domains`, `.config.problems`: planning inputs and scenario libraries under application home.
- `service.acting.working`, `.config.agent`: acting working folder and agent properties under application home.
- Agent properties: planner/executive classes, platform class, and `platform_config_file`. Leave `platform_config_file` blank to use `mqtt_middleware.xml` in the acting working directory, where deployment uploads are saved. Explicit relative paths resolve against `application.home`. Setup writes absolute deployment paths into `active-agent.properties` and points `model` to the selected-domain snapshot.
- `service.mqtt.broker.uri`, `.user`, `.passwd`, `.publish`: executive/planner broker configuration. Acting requires the broker; the existing broker service expects `.publish=yes` to connect. The dedicated dashboard monitor connects independently while viewed.
- `service.mqtt.topic.plan`: optional plan publication topic.
- `service.acting.monitor.dispatch-topic` / `.feedback-topic`: monitored pair, matching the deployment mapping.
- `spring.data.mongodb.uri` configures the shared MongoDB client for symbol grounding and analytics.
- `service.analytics.*` sets the report database, collection names, and retry journal directory. The checked-in configuration uses database `platinum` and collections `analytics_planning`, `analytics_acting`, `analytics_requests`, and `analytics_session_events`.

Create/populate the configured runtime folders with domain/problem libraries, agent properties, and deployment mapping. Source resources are provided under `ws/src/main/resources`; ensure configured absolute paths point to your runtime files rather than another machine's directories. Supply broker/database settings for your environment rather than copying example credentials.

The browser loads Bootstrap, Monaco, JSONEditor, and the Planning timeline library from CDNs; those features require access to their assets.

### Containers

If the application and MQTT broker run in separate containers on the same host, place them on a shared Docker network and configure the broker URI using its container hostname (for example `tcp://mqtt-broker:1883`). `localhost` inside a container refers to that container. Publish the configured web port (default `8181`) and mount/populate the runtime data directory used by `application.home`.

### Validation

Java tests are in `ws/src/test/java`; JavaScript checks can be run with:

```sh
node --test ws/src/test/js/acting-monitor.test.js
```

Targeted tests cover rendered pages, shared model snapshots, execution summaries, MQTT message correlation, and feedback validation without contacting the live broker. Live end-to-end testing still requires an appropriate domain, goal, mapping, MQTT broker, and execution platform (or manual test feedback).

## Analytics

The server records new activity while the Analytics and Acting tabs are closed. Planning reports retain the DDL and PDL used for synthesis, the outcome, solver time, search steps, and the resulting plan and quality measurements when available. Acting reports grow as each goal is buffered, planned, executed, or repaired. Inspect the goal and model, each generated plan, dispatch and feedback events, and the executive outcome.

1. Open **Analytics**, choose **Acting**, **Planning**, or **Requests**, and apply the optional status and date filters with **Refresh**.
2. Select a metric to compare the sessions on the current page. For example, compare solving time or search steps in Planning, or execution and repair time in Acting.
3. Choose **Inspect** and expand events to see their payloads. Use **Export filtered CSV** for summaries across all matching pages, **Export events CSV** for one session’s event history, or **Download session JSON** for the full report with nested inputs and plans.

During a MongoDB outage, the application queues writes in the local journal and retries them. Keep that directory on persistent storage and check the storage banner before exporting a recent session. Reports still open from an earlier application run have an unknown final outcome. See [Persistent analytics](docs/analytics.md) for metric definitions, storage behavior, and API routes.
