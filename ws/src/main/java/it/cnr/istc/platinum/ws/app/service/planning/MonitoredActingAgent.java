package it.cnr.istc.platinum.ws.app.service.planning;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import it.cnr.istc.pst.platinum.control.acting.GoalOrientedActingAgent;
import it.cnr.istc.pst.platinum.control.lang.Goal;
import it.cnr.istc.pst.platinum.control.lang.TokenDescription;
import java.time.Instant;
import java.util.*;
import org.bson.Document;
import it.cnr.istc.platinum.ws.app.service.analytics.*;
import it.cnr.istc.platinum.ws.app.service.middleware.mqtt.platform.MqttPlatformProxy;
import it.cnr.istc.pst.platinum.control.lang.AgentTaskDescription;

/** Observes the executive lifecycle, including goals received through MQTT. */
public class MonitoredActingAgent extends GoalOrientedActingAgent {
    private Analytics analytics;
    private Document environment;
    private final Map<AgentTaskDescription,String> sessions = Collections.synchronizedMap(new IdentityHashMap<>());

    void configureAnalytics(Analytics analytics, String configuration, String selectedModel) {
        this.analytics = analytics;
        environment = new Document("selectedModel", selectedModel);
        var properties = new Properties();
        try (var input = java.nio.file.Files.newInputStream(java.nio.file.Path.of(configuration))) {
            properties.load(input);
            for (String key : List.of("planner", "executive", "platform")) environment.put(key, properties.getProperty(key));
            environment.put("domain", ReportData.file(properties.getProperty("model")));
            environment.put("platformMapping", ReportData.file(properties.getProperty("platform_config_file")));
        } catch (Exception e) { environment.put("captureError", e.toString()); }
        if (proxy instanceof MqttPlatformProxy mqtt) mqtt.setAnalytics(analytics);
    }

    private String session(Goal goal) { return sessions.get(goal.getTaskDescription()); }

    private void record(Goal goal, String type, Document payload, Document summary) {
        if (analytics != null) analytics.record("acting", session(goal), type, payload, summary);
    }

    @Override public void buffer(AgentTaskDescription task) {
        if (analytics != null) {
            var request = new Document("goal", Document.parse(describeTask(task).toString())).append("environment", environment)
                .append("source", Analytics.REQUEST.get() == null ? "platform" : "http");
            String id = analytics.begin("acting", request);
            sessions.put(task, id);
            analytics.record("acting", id, "GOAL_BUFFERED", new Document(),
                new Document("status", "BUFFERED").append("taskId", task.getId()));
        }
        super.buffer(task);
    }

    private Document counters(Goal goal) {
        return new Document("planningAttempts", goal.getPlanningAttempts()).append("executionAttempts", goal.getExecutionAttempts())
            .append("repairAttempts", goal.getContingencyHandlingAttempts()).append("totalPlanningTimeMs", goal.getTotalPlanningTime())
            .append("totalExecutionTimeMs", goal.getTotalExecutionTime()).append("totalRepairTimeMs", goal.getTotalContingencyHandlingTime())
            .append("executionTick", goal.getExecutionTick());
    }

    private Document executionTrace(Goal goal) {
        var result = counters(goal);
        var trace = new ArrayList<Document>();
        try {
            if (goal.getPlan() != null) {
                var components = new LinkedHashSet<String>();
                goal.getPlan().getAllTimelines().forEach(timeline -> components.add(timeline.getComponent().getName()));
                for (String component : components) {
                    for (var node : goal.getExecutionTraceByComponentName(component)) {
                        trace.add(new Document("planTokenId", node.getId()).append("component", component)
                            .append("signature", node.getGroundSignature()).append("status", String.valueOf(node.getStatus()))
                            .append("start", Arrays.stream(node.getStart()).boxed().toList())
                            .append("end", Arrays.stream(node.getEnd()).boxed().toList()));
                    }
                }
            }
        } catch (RuntimeException e) { result.put("traceCaptureError", e.toString()); }
        return result.append("executionTrace", trace);
    }

    @Override protected boolean plan(Goal goal) throws InterruptedException { return measurePlan(goal, false); }
    @Override protected boolean repair(Goal goal) throws InterruptedException { return measurePlan(goal, true); }

    private boolean measurePlan(Goal goal, boolean repair) throws InterruptedException {
        String phase = repair ? "REPLANNING" : "PLANNING";
        var prior = goal.getPlan();
        int attempt = goal.getPlanningAttempts() + 1;
        record(goal, phase + "_STARTED", new Document("attempt", attempt)
            .append("failureCause", Objects.toString(goal.getFailureCause(), null)), new Document("status", phase));
        long start = System.nanoTime();
        MeasuredSolver.reset();
        try {
            boolean ok = repair ? super.repair(goal) : super.plan(goal);
            double elapsed = ReportData.elapsed(start);
            boolean reused = repair && prior == goal.getPlan();
            Document payload = ReportData.plan(ok ? goal.getPlan() : null, mapper);
            Document metrics = payload.get("metrics", Document.class);
            metrics.putAll(MeasuredSolver.take());
            payload.append("attempt", attempt).append("wallTimeMs", elapsed).append("planReused", reused).append("counters", counters(goal));
            Document summary = counters(goal).append("status", ok ? "PLANNED" : "FAILED");
            if (ok && !reused) summary.putAll(metrics);
            record(goal, phase + (ok ? "_COMPLETED" : "_FAILED"), payload, summary);
            return ok;
        } catch (InterruptedException | RuntimeException e) {
            record(goal, phase + "_FAILED", MeasuredSolver.take().append("error", e.toString()).append("wallTimeMs", ReportData.elapsed(start)),
                new Document("status", e instanceof InterruptedException ? "INTERRUPTED" : "FAILED").append("endedAt", new Date()));
            throw e;
        }
    }

    @Override protected void finish(Goal goal) {
        super.finish(goal);
        terminal(goal, "COMPLETED");
    }

    private void terminal(Goal goal, String status) {
        record(goal, "GOAL_" + status, counters(goal).append("failureCause", Objects.toString(goal.getFailureCause(), null)),
            counters(goal).append("status", status).append("endedAt", new Date()));
        sessions.remove(goal.getTaskDescription());
    }

    @Override public void stop() throws InterruptedException {
        try {
            if (getStatus() != it.cnr.istc.pst.platinum.control.acting.ActingAgentStatus.OFFLINE) super.stop();
        } finally {
            if (analytics != null) synchronized (sessions) {
                sessions.values().forEach(id -> analytics.record("acting", id, "AGENT_STOPPED", new Document(),
                    new Document("status", "INTERRUPTED").append("endedAt", new Date())));
                sessions.clear();
            }
        }
    }

    private static final ObjectMapper JSON = new ObjectMapper();
    private volatile JsonNode executingGoal;
    private volatile JsonNode lastExecution;

    public JsonNode getLastExecution() {
        JsonNode snapshot = lastExecution;
        return snapshot == null ? null : snapshot.deepCopy();
    }

    static ObjectNode completedSnapshot(JsonNode execution, String outcome) {
        ObjectNode result = execution.deepCopy();
        result.put("outcome", outcome);
        result.put("executionEndedAt", Instant.now().toString());
        return result;
    }

private final it.cnr.istc.platinum.ws.app.service.middleware.mqtt.JsonMappingService mapper;

public MonitoredActingAgent(String configuration, it.cnr.istc.platinum.ws.app.service.middleware.mqtt.JsonMappingService mapper) {
    super(configuration);
    this.mapper = mapper;
}

static ObjectNode describeExecution(Goal goal, it.cnr.istc.platinum.ws.app.service.middleware.mqtt.JsonMappingService mapper) {
    ObjectNode result = describe(goal);
    result.putNull("plan");
    if (goal.getPlan() != null) {
        try { result.set("plan", mapper.plan2json(goal.getPlan())); }
        catch (Exception ex) { result.put("planError", "Execution plan visualization unavailable"); }
    }
    return result;
}


    public JsonNode getExecutingGoal() {
        JsonNode snapshot = executingGoal;
        return snapshot == null ? null : snapshot.deepCopy();
    }

    static ObjectNode describe(Goal goal) {
        return describeTask(goal.getTaskDescription()).put("executionStartedAt", Instant.now().toString());
    }

    private static ObjectNode describeTask(AgentTaskDescription task) {
        ObjectNode result = JSON.createObjectNode();
        result.put("id", Long.toString(task.getId()));
        var goals = result.putArray("goals");
        var facts = result.putArray("facts");
        task.getGoals().forEach(token -> goals.add(describe(token)));
        task.getFacts().forEach(token -> facts.add(describe(token)));
        return result;
    }

    private static ObjectNode describe(TokenDescription token) {
        ObjectNode result = JSON.createObjectNode();
        result.put("component", token.getComponent());
        result.put("predicate", token.getValue());
        result.set("parameters", JSON.valueToTree(token.getLabels()));
        result.set("start", JSON.valueToTree(token.getStart()));
        result.set("end", JSON.valueToTree(token.getEnd()));
        result.set("duration", JSON.valueToTree(token.getDuration()));
        return result;
    }

@Override
protected void abort(Goal goal) {
    terminal(goal, "ABORTED");
    super.abort(goal);
    JsonNode snapshot = lastExecution;
    if (snapshot != null && snapshot.path("id").asText().equals(Long.toString(goal.getTaskDescription().getId()))) {
        // Repair can fail after execute() returned its replanning result.
        lastExecution = completedSnapshot(snapshot, "ABORTED");
    }
}

    @Override
    protected int execute(Goal goal) throws InterruptedException {
        executingGoal = describeExecution(goal, mapper);
        if (proxy instanceof MqttPlatformProxy mqtt) mqtt.setAnalyticsSession(session(goal));
        var started = new Document("status", "EXECUTING").append("lastExecutionStartedAt", new Date());
        if (goal.getExecutionAttempts() == 0) started.put("executionStartedAt", new Date());
        record(goal, "EXECUTION_STARTED", new Document("tick", goal.getExecutionTick()), started);
        long start = System.nanoTime();
        try {
            int code = super.execute(goal);
            lastExecution = completedSnapshot(executingGoal,
                    code == 1 ? "COMPLETED" : code == 2 ? "REPLANNING" : "ABORTED");
            record(goal, "EXECUTION_ENDED", executionTrace(goal).append("code", code).append("wallTimeMs", ReportData.elapsed(start))
                .append("failureCause", Objects.toString(goal.getFailureCause(), null)),
                counters(goal).append("status", code == 1 ? "FINISHING" : code == 2 ? "REPLANNING" : "ABORTED"));
            return code;
        } catch (InterruptedException ex) {
            lastExecution = completedSnapshot(executingGoal, "INTERRUPTED");
            terminal(goal, "INTERRUPTED");
            throw ex;
        } catch (RuntimeException ex) {
            lastExecution = completedSnapshot(executingGoal, "FAILED");
            terminal(goal, "FAILED");
            throw ex;
        } finally {
            if (proxy instanceof MqttPlatformProxy mqtt) mqtt.setAnalyticsSession(null);
            executingGoal = null;
        }
    }
}
