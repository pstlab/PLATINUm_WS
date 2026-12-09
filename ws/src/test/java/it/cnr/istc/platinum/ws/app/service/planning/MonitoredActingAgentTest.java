package it.cnr.istc.platinum.ws.app.service.planning;
import org.junit.jupiter.api.Test;
import it.cnr.istc.pst.platinum.control.lang.*;
import static org.junit.jupiter.api.Assertions.*;
class MonitoredActingAgentTest {
    @Test void describesActualExecutiveGoalAndFacts() {
        var task = new AgentTaskDescription(42);
        task.addGoalDescription(new TokenDescription("robot", "move", new String[]{"A"}));
        task.addFactDescription(new TokenDescription("robot", "idle"));
        var snapshot = MonitoredActingAgent.describe(new Goal(task));
        assertEquals("42", snapshot.path("id").asText());
        assertEquals("move", snapshot.path("goals").get(0).path("predicate").asText());
        assertEquals("A", snapshot.path("goals").get(0).path("parameters").get(0).asText());
        assertEquals("idle", snapshot.path("facts").get(0).path("predicate").asText());
    }
@Test void exposesOnlyTheExecutingGoalsPlanAndHandlesSerializationFailure() throws Exception {
    var task = new AgentTaskDescription(99);
    var goal = new Goal(task);
    var mapper = org.mockito.Mockito.mock(it.cnr.istc.platinum.ws.app.service.middleware.mqtt.JsonMappingService.class);
    assertTrue(MonitoredActingAgent.describeExecution(goal, mapper).path("plan").isNull());
    var plan = org.mockito.Mockito.mock(it.cnr.istc.pst.platinum.ai.framework.microkernel.lang.plan.SolutionPlan.class);
    goal.setPlan(plan);
    var expected = new com.fasterxml.jackson.databind.ObjectMapper().createObjectNode().put("horizon", 100);
    org.mockito.Mockito.when(mapper.plan2json(plan)).thenReturn(expected);
    assertEquals(expected, MonitoredActingAgent.describeExecution(goal, mapper).path("plan"));
    org.mockito.Mockito.when(mapper.plan2json(plan)).thenThrow(new java.io.IOException("unavailable"));
    var snapshot = MonitoredActingAgent.describeExecution(goal, mapper);
    assertTrue(snapshot.path("plan").isNull());
    assertTrue(snapshot.has("planError"));
    assertEquals("99", snapshot.path("id").asText());
}
}
