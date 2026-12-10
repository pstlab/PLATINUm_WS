# Persistent analytics

The Analytics tab records new activity server-side. It uses the Spring MongoDB client configured by `spring.data.mongodb.uri`. With the supplied localhost URI, the reports are stored on the local MongoDB server.

| Property | Default |
| --- | --- |
| `service.analytics.database` | `platinum` |
| `service.analytics.planning-collection` | `analytics_planning` |
| `service.analytics.acting-collection` | `analytics_acting` |
| `service.analytics.request-collection` | `analytics_requests` |
| `service.analytics.event-collection` | `analytics_session_events` |
| `service.analytics.journal` | `${application.home}/analytics-spool` |

Keep the MongoDB data directory or container volume and the analytics database and collection settings stable across restarts. On startup, the application ensures indexes exist and resumes pending writes. Changing the MongoDB server, database, or collection names changes which data Analytics reads. Check the effective database and collection names in `/api/analytics/health` before migrating an existing installation. Copy existing summaries, events, and any GridFS payloads when changing storage destinations.

The MongoDB account needs read, write and index creation access to this database. Use one persistent journal directory per application process. Reports are written incrementally. Pending files replay after MongoDB reconnects or the application restarts. A local journal write failure appears in Analytics and the server logs. MongoDB storage errors leave the pending entries available for retry. Reports have no automatic expiration. Back up the configured collections and the `analytics_payloads` GridFS bucket, which stores payloads over 512 KiB.

Planning reports include input snapshots and SHA-256 hashes, request and phase timestamps, solver time, actual search iterations, solution depth, plan cost, makespan bounds, controllability, counts, plan JSON and constraints. The archived DDL and PDL are copies of the files supplied to the planner.

Acting reports include the buffered goal and facts, loaded domain and mapping snapshots, planning and repair attempts with their plans, execution start and end, outcome, available failure cause, and command and feedback events. Command IDs and plan-token IDs are separate fields. Feedback from a known command remains linked to its original session within a proxy lifetime. Unmatched feedback is stored under Requests. The current wire protocol can reuse command IDs after agent setup, so correlation across proxy resets requires a session identifier in the protocol.

Timestamps are observed at the application and stored as UTC instants. Durations use milliseconds. Makespan and token interval bounds use model time units. Search steps are available for the application’s instrumented solver. An alternate planner can leave those fields empty. The engine includes repair time in cumulative planning time, so those totals overlap. A nonterminal report from an earlier application run has an unknown final outcome. Broker acknowledgement confirms MQTT publication and executive outcome confirms goal completion.

The request log records method, route, HTTP status, elapsed time and propagated errors for planning and acting operations. The `X-Analytics-Request-Id` response header links HTTP requests to session reports. The request log excludes regular dashboard polling.

## Reading and exporting reports

Use **Analytics** at `/analytics` to filter by activity, status and receipt time. The comparison chart shows the current report page. Each session has a summary and individually expandable events. Filtered CSV includes every matching report. Event CSV includes one row per event with a JSON payload column. Session JSON preserves the nested inputs, plans and events.

The read-only API prefix is `/api/analytics`. Use `planning`, `acting` or `requests` for `{kind}`.

| GET path | Result |
| --- | --- |
| `/health` | Storage status and pending events |
| `/{kind}` | Summaries, with optional `status`, ISO-8601 `from` and `to`, and `offset` |
| `/{kind}/export.csv` | All summaries matching the filters |
| `/{kind}/{id}/events` | Event headers, with optional `offset` |
| `/events/{id}/payload` | Complete event and payload |
| `/{kind}/{id}/events.csv` | Complete event CSV |
| `/{kind}/{id}/export.json` | Summary and complete events |

Export terminal sessions for stable publication datasets. Review exported models, goals and platform payloads before sharing them.
