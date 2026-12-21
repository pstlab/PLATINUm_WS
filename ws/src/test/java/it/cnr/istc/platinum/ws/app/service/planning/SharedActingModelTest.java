package it.cnr.istc.platinum.ws.app.service.planning;

import java.nio.file.*;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.util.ReflectionTestUtils;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SharedActingModelTest {
    @TempDir Path temp;
    @Test void selectedModelIsSnapshottedAndChangesRequireSetup() throws Exception {
        var acting = new ActingService();
        var planning = mock(PlanningService.class);
        ReflectionTestUtils.setField(acting,"planning",planning);
        ReflectionTestUtils.setField(acting,"home",temp.toString());
        ReflectionTestUtils.setField(acting,"working","working");
        Path domain=temp.resolve("domain.ddl"), config=temp.resolve("agent.properties");
        Files.writeString(domain,"first model");
        Files.createDirectories(temp.resolve("working"));
        Path mapping = Files.writeString(temp.resolve("working/mqtt_middleware.xml"), "<mapping/>");
        Files.writeString(config,"model=obsolete.ddl\nplatform=test.Platform\nplatform_config_file=/old-host/working/mqtt_middleware.xml\n");
        when(planning.getDomainDescriptionFile()).thenReturn(domain.toString());
        String generated=acting.prepareSelectedModel(config.toString());
        var properties=new Properties();
        try(var stream=Files.newInputStream(Path.of(generated))) { properties.load(stream); }
        assertEquals("first model",Files.readString(Path.of(properties.getProperty("model"))));
        assertEquals(mapping.toString(),properties.getProperty("platform_config_file"));
        assertFalse(acting.getModelInfo().path("requiresSetup").asBoolean());
        Files.writeString(domain,"second model");
        assertTrue(acting.getModelInfo().path("requiresSetup").asBoolean());
        assertEquals("first model",Files.readString(Path.of(properties.getProperty("model"))));
        assertTrue(Files.readString(config).contains("model=obsolete.ddl"));
    }
    @Test void requiresModelSelectionAndPreservesAbsolutePaths() {
        var planning=new PlanningService();
        ReflectionTestUtils.setField(planning,"home",temp.toString()+"/");
        assertNull(planning.getDomainDescriptionFile());
        planning.setDomainDescriptionFile(temp.resolve("absolute.ddl").toString());
        assertEquals(temp.resolve("absolute.ddl").toString(),planning.getDomainDescriptionFile());
        planning.setProblemDescriptionFile("relative.pdl");
        assertEquals(temp.resolve("relative.pdl").toString(),planning.getProblemDescriptionFile());
        var acting=new ActingService();
        ReflectionTestUtils.setField(acting,"planning",new PlanningService());
        assertThrows(it.cnr.istc.platinum.ws.app.service.ex.PlannerConfigurationException.class, () -> acting.prepareSelectedModel("missing"));
    }
    @Test void terminalOutcomeDoesNotMutateActiveSnapshot() {
        var source=new com.fasterxml.jackson.databind.ObjectMapper().createObjectNode().put("id","1");
        var completed=MonitoredActingAgent.completedSnapshot(source,"COMPLETED");
        assertEquals("COMPLETED",completed.path("outcome").asText());
        assertTrue(completed.has("executionEndedAt"));
        assertFalse(source.has("outcome"));
        assertEquals("INTERRUPTED",MonitoredActingAgent.completedSnapshot(source,"INTERRUPTED").path("outcome").asText());
    }
}
