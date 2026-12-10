package it.cnr.istc.platinum.ws.app.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import it.cnr.istc.platinum.ws.app.service.analytics.Analytics;
import org.bson.Document;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import jakarta.servlet.http.HttpServletResponse;
import java.io.*;
import java.time.Instant;
import java.util.*;

@Controller
public class AnalyticsController {
    private static final List<String> COLUMNS = List.of("_id", "kind", "status", "startedAt", "endedAt", "requestId",
        "runId", "taskId", "method", "path", "httpStatus", "durationMs", "solvingTimeMs", "solverWallTimeMs",
        "solvingSteps", "solutionDepth", "planCost", "makespanLower", "makespanUpper", "controllability", "tokenCount",
        "planningAttempts", "executionAttempts", "repairAttempts", "totalPlanningTimeMs", "totalExecutionTimeMs", "totalRepairTimeMs");
    private final Analytics analytics;
    private final ObjectMapper json;
    public AnalyticsController(Analytics analytics, ObjectMapper json) { this.analytics = analytics; this.json = json; }

    @GetMapping("/analytics") public String page(Model model) {
        model.addAttribute("page", "analytics");
        return "analytics";
    }

    @GetMapping("/api/analytics/health") @ResponseBody
    public Document health() { return analytics.health(); }

    @GetMapping("/api/analytics/{kind}") @ResponseBody
    public List<Document> reports(@PathVariable String kind, @RequestParam(required=false) String status,
            @RequestParam(required=false) String from, @RequestParam(required=false) String to,
            @RequestParam(defaultValue="0") int offset) {
        return analytics.reports(kind, status, instant(from), instant(to)).skip(Math.max(offset, 0)).limit(50).into(new ArrayList<>());
    }

    @GetMapping("/api/analytics/{kind}/{id}/events") @ResponseBody
    public List<Document> events(@PathVariable String kind, @PathVariable String id, @RequestParam(defaultValue="0") int offset) {
        requireReport(kind, id);
        return analytics.events(kind, id).projection(com.mongodb.client.model.Projections.exclude("payload"))
            .skip(Math.max(offset, 0)).limit(50).into(new ArrayList<>());
    }

    @GetMapping("/api/analytics/events/{id}/payload") @ResponseBody
    public Document payload(@PathVariable String id) throws IOException {
        var event = analytics.resolve(analytics.event(id));
        if (event == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return event;
    }

    @GetMapping("/api/analytics/{kind}/export.csv")
    public void summariesCsv(@PathVariable String kind, @RequestParam(required=false) String status,
            @RequestParam(required=false) String from, @RequestParam(required=false) String to, HttpServletResponse response) throws IOException {
        try (var rows = analytics.reports(kind, status, instant(from), instant(to)).iterator();
             var output = csvDownload(response, "sessions.csv")) {
            row(output, COLUMNS);
            while (rows.hasNext()) {
                var document = rows.next();
                row(output, COLUMNS.stream().map(document::get).toList());
            }
        }
    }

    @GetMapping("/api/analytics/{kind}/{id}/events.csv")
    public void eventsCsv(@PathVariable String kind, @PathVariable String id, HttpServletResponse response) throws IOException {
        requireReport(kind, id);
        try (var rows = analytics.events(kind, id).iterator(); var output = csvDownload(response, "session-events.csv")) {
            row(output, List.of("sessionId", "eventId", "timestampUTC", "sequence", "type", "payloadJSON"));
            while (rows.hasNext()) {
                var event = analytics.resolve(rows.next());
                row(output, List.of(id, event.getString("_id"), event.getDate("timestamp"), event.get("sequence"),
                    event.getString("type"), json.writeValueAsString(event.get("payload"))));
            }
        }
    }

    @GetMapping("/api/analytics/{kind}/{id}/export.json")
    public void sessionJson(@PathVariable String kind, @PathVariable String id, HttpServletResponse response) throws IOException {
        Document report = requireReport(kind, id);
        response.setContentType("application/json");
        response.setHeader("Content-Disposition", "attachment; filename=session.json");
        try (var rows = analytics.events(kind, id).iterator(); var output = json.createGenerator(response.getOutputStream())) {
            output.writeStartObject();
            output.writeObjectField("session", report);
            output.writeArrayFieldStart("events");
            while (rows.hasNext()) output.writeObject(analytics.resolve(rows.next()));
            output.writeEndArray();
            output.writeEndObject();
        }
    }

    private Document requireReport(String kind, String id) {
        var report = analytics.report(kind, id);
        if (report == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return report;
    }

    private static Instant instant(String value) { return value == null || value.isBlank() ? null : Instant.parse(value); }

    private static Writer csvDownload(HttpServletResponse response, String name) throws IOException {
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=" + name);
        return response.getWriter();
    }

    static String csv(Object value) {
        String text = value == null ? "" : value instanceof Date date ? date.toInstant().toString() : value.toString();
        String trimmed = text.stripLeading();
        if (value instanceof String && ((!trimmed.isEmpty() && "=+-@".indexOf(trimmed.charAt(0)) >= 0)
                || text.startsWith("\t") || text.startsWith("\r") || text.startsWith("\n"))) text = "'" + text;
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }
    private static void row(Writer writer, List<?> values) throws IOException {
        writer.write(values.stream().map(AnalyticsController::csv).collect(java.util.stream.Collectors.joining(",")) + "\r\n");
    }

    @ExceptionHandler({IllegalArgumentException.class, java.time.DateTimeException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST) @ResponseBody
    public Map<String,String> invalid() { return Map.of("error", "Invalid report type or date filter"); }

    @ExceptionHandler(com.mongodb.MongoException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE) @ResponseBody
    public Map<String,String> unavailable() { return Map.of("error", "Analytics database is unavailable"); }
}
