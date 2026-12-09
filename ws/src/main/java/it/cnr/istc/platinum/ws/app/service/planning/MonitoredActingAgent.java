package it.cnr.istc.platinum.ws.app.service.planning;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import it.cnr.istc.pst.platinum.control.acting.GoalOrientedActingAgent;
import it.cnr.istc.pst.platinum.control.lang.Goal;
import it.cnr.istc.pst.platinum.control.lang.TokenDescription;
import java.time.Instant;

/** Observes the executive lifecycle, including goals received through MQTT. */
public class MonitoredActingAgent extends GoalOrientedActingAgent {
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
        ObjectNode result = JSON.createObjectNode();
        result.put("id", Long.toString(goal.getTaskDescription().getId()));
        result.put("executionStartedAt", Instant.now().toString());
        var goals = result.putArray("goals");
        var facts = result.putArray("facts");
        goal.getTaskDescription().getGoals().forEach(token -> goals.add(describe(token)));
        goal.getTaskDescription().getFacts().forEach(token -> facts.add(describe(token)));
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
        try {
            int code = super.execute(goal);
            lastExecution = completedSnapshot(executingGoal,
                    code == 1 ? "COMPLETED" : code == 2 ? "REPLANNING" : "ABORTED");
            return code;
        } catch (InterruptedException ex) {
            lastExecution = completedSnapshot(executingGoal, "INTERRUPTED");
            throw ex;
        } catch (RuntimeException ex) {
            lastExecution = completedSnapshot(executingGoal, "FAILED");
            throw ex;
        } finally { executingGoal = null; }
    }
}
