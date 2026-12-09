package it.cnr.istc.platinum.ws.app.controller;
import com.fasterxml.jackson.databind.ObjectMapper;
import it.cnr.istc.platinum.ws.app.service.middleware.mqtt.ActingMonitorService;
import it.cnr.istc.platinum.ws.app.service.planning.ActingService;
import it.cnr.istc.pst.platinum.control.acting.ActingAgentStatus;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
class ActingMonitorControllerTest {
    @Test void exposesGoalAndRejectsFeedbackWhenNotExecuting() throws Exception {
        var monitor = mock(ActingMonitorService.class);
        var acting = mock(ActingService.class);
        var json = new ObjectMapper();
        when(monitor.snapshot()).thenReturn(json.createObjectNode().put("connected", true));
        when(acting.getStatus()).thenReturn(ActingAgentStatus.READY);
        var mvc = MockMvcBuilders.standaloneSetup(new ActingMonitorController(monitor, acting)).build();
        mvc.perform(get("/api/act/monitor")).andExpect(status().isOk()).andExpect(jsonPath("$.agentStatus").value("READY"));
        mvc.perform(post("/api/act/monitor/feedback").contentType("application/json").content("{\"sequence\":1,\"code\":0}"))
            .andExpect(status().isConflict());
        verify(monitor, never()).sendFeedback(any());
        when(acting.getStatus()).thenReturn(ActingAgentStatus.EXECUTING);
        when(monitor.sendFeedback(any())).thenReturn(json.createObjectNode().put("message", "Published"));
        mvc.perform(post("/api/act/monitor/feedback").contentType("application/json").content("{\"sequence\":1,\"code\":0}"))
            .andExpect(status().isOk());
        verify(monitor).sendFeedback(any());
    }
}
