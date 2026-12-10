package it.cnr.istc.platinum.ws.app.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import it.cnr.istc.platinum.ws.app.service.middleware.mqtt.ActingMonitorService;
import it.cnr.istc.platinum.ws.app.service.planning.ActingService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(value = "/api/act/monitor", produces = "application/json")
public class ActingMonitorController {
    private final ActingMonitorService monitor;
    private final ActingService acting;
    public ActingMonitorController(ActingMonitorService monitor, ActingService acting) {
        this.monitor = monitor; this.acting = acting;
    }
@ExceptionHandler(org.springframework.web.server.ResponseStatusException.class)
public org.springframework.http.ResponseEntity<java.util.Map<String, String>> monitorError(org.springframework.web.server.ResponseStatusException ex) {
    return org.springframework.http.ResponseEntity.status(ex.getStatusCode())
            .body(java.util.Map.of("message", ex.getReason() == null ? "Monitor request failed" : ex.getReason()));
}
@GetMapping public ObjectNode snapshot() {

        ObjectNode result = monitor.snapshot();
        result.put("agentStatus", acting.getStatus().name());
        result.set("currentGoal", acting.getExecutingGoal());
        result.set("lastExecution", acting.getLastExecution());
        result.set("model", acting.getModelInfo());
        return result;
    }
    @DeleteMapping("/history/{feed}")
    @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void clearHistory(@PathVariable String feed) {
        monitor.clearHistory(feed);
    }

    @PostMapping(value = "/feedback", consumes = "application/json")
    public ObjectNode feedback(@RequestBody JsonNode request) {
        if (acting.getStatus() != it.cnr.istc.pst.platinum.control.acting.ActingAgentStatus.EXECUTING)
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT, "Agent is not executing");
        return monitor.sendFeedback(request);
    }

}
