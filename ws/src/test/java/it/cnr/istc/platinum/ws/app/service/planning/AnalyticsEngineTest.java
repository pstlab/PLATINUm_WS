package it.cnr.istc.platinum.ws.app.service.planning;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.test.util.ReflectionTestUtils;
import org.mockito.ArgumentCaptor;
import org.bson.Document;
import java.nio.file.*;
import it.cnr.istc.platinum.ws.app.service.analytics.Analytics;
import it.cnr.istc.platinum.ws.app.service.middleware.mqtt.*;
import it.cnr.istc.pst.platinum.ai.framework.domain.PlanDataBaseBuilder;
import it.cnr.istc.pst.platinum.control.acting.ActingAgentStatus;
import it.cnr.istc.pst.platinum.control.lang.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@EnabledIfEnvironmentVariable(named="ANALYTICS_ENGINE_TEST", matches="true")
class AnalyticsEngineTest {
    @TempDir Path temp;
    @Test @Timeout(20) void bufferedGoalHasSolverMeasurementsAndTerminalResult() throws Exception {
        Path domain = Files.writeString(temp.resolve("model.ddl"), """
            DOMAIN test { TEMPORAL_MODULE temporal_module = [0, 10], 100;
            COMP_TYPE SingletonStateVariable Mode (Idle(), Work()) {
                VALUE Idle() [1, +INF] MEETS { Work(); }
                VALUE Work() [1, 1] MEETS { Idle(); }
            }
            COMPONENT Robot {FLEXIBLE state(primitive)} : Mode; }
            """);
        Path config = Files.writeString(temp.resolve("agent.properties"),
            "model=" + domain + "\nplanner=" + ApplicationPlanner.class.getName() + "\nexecutive="
            + ApplicationExecutive.class.getName() + "\ndisplay_plan=0\nplatform=\n");
        var mapper = new JsonMappingService();
        ReflectionTestUtils.setField(mapper, "mapper", new com.fasterxml.jackson.databind.ObjectMapper());
        var reports = mock(Analytics.class);
        when(reports.begin(eq("acting"), any())).thenReturn("session");
        var agent = new MonitoredActingAgent(config.toString(), mapper);
        agent.configureAnalytics(reports, config.toString(), domain.toString());
        ReflectionTestUtils.setField(agent, "pdb", PlanDataBaseBuilder.createAndSet(domain.toString()));
        ReflectionTestUtils.setField(agent, "status", ActingAgentStatus.READY);
        var task = new AgentTaskDescription(1);
        task.addFactDescription(new TokenDescription("Robot", "Idle", new String[0], new long[]{0,0}, new long[]{1,1}, new long[]{1,1}));
        task.addGoalDescription(new TokenDescription("Robot", "Work", new String[0], new long[]{1,1}, new long[]{2,2}, new long[]{1,1}));
        agent.buffer(task);
        var goal = new Goal(task);
        goal.setStatus(GoalStatus.SELECTED);
        assertTrue(agent.plan(goal));
        var payload = ArgumentCaptor.forClass(Document.class);
        verify(reports).record(eq("acting"), eq("session"), eq("PLANNING_COMPLETED"), payload.capture(), any());
        assertTrue(((Number) payload.getValue().get("metrics", Document.class).get("solvingSteps")).longValue() > 0);
        assertNotNull(payload.getValue().get("plan"));
        assertEquals(1, agent.execute(goal));
        agent.finish(goal);
        verify(reports).record(eq("acting"), eq("session"), eq("GOAL_COMPLETED"), any(), any());
    }
}
