package it.cnr.istc.platinum.ws.app.service.analytics;

import org.bson.Document;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.HexFormat;
import it.cnr.istc.platinum.ws.app.service.middleware.mqtt.JsonMappingService;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.lang.plan.SolutionPlan;

public final class ReportData {
    private ReportData() {}
    public static Document file(String path) {
        var result = new Document("path", path);
        if (path == null) return result;
        try {
            byte[] bytes = Files.readAllBytes(Path.of(path));
            result.append("sha256", HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)));
            result.append("content", new String(bytes, java.nio.charset.StandardCharsets.UTF_8));
        } catch (Exception e) { result.put("captureError", e.toString()); }
        return result;
    }

    public static Document plan(SolutionPlan plan, JsonMappingService mapper) {
        var result = new Document();
        var metrics = new Document();
        result.put("metrics", metrics);
        if (plan == null) return result;
        try {
            metrics.append("solvingTimeMs", plan.getSolvingTime()).append("horizon", plan.getHorizon())
                .append("controllability", String.valueOf(plan.getPlanControllabilityType()))
                .append("makespanLower", plan.getMakespan()[0]).append("makespanUpper", plan.getMakespan()[1])
                .append("timelineCount", plan.getAllTimelines().size()).append("relationCount", plan.getRelations().size())
                .append("tokenCount", plan.getAllTimelines().stream().mapToInt(t -> t.getTokens().size()).sum());
            var node = plan.getSolutionNode();
            if (node != null) metrics.append("solutionDepth", node.getDepth()).append("planCost", node.getPlanCost())
                .append("remainingFlaws", node.getNumberOfFlaws());
            result.append("plan", Document.parse(mapper.plan2json(plan).toString()));
            var observations = new java.util.ArrayList<Document>();
            for (var timeline : plan.getObservations()) {
                var tokens = new java.util.ArrayList<Document>();
                for (var token : timeline.getTokens()) {
                    var interval = token.getInterval();
                    tokens.add(new Document("id", token.getId()).append("signature", token.getPredicate().getGroundSignature())
                        .append("start", java.util.List.of(interval.getStartTime().getLowerBound(), interval.getStartTime().getUpperBound()))
                        .append("end", java.util.List.of(interval.getEndTime().getLowerBound(), interval.getEndTime().getUpperBound()))
                        .append("duration", java.util.List.of(interval.getDurationLowerBound(), interval.getDurationUpperBound())));
                }
                observations.add(new Document("name", timeline.getName()).append("tokens", tokens));
            }
            result.append("observations", observations);
            result.append("constraints", plan.getRelations().stream().map(Object::toString).toList());
        } catch (Exception e) { result.put("captureError", e.toString()); }
        return result;
    }

    public static double elapsed(long start) { return (System.nanoTime() - start) / 1_000_000.0; }
}
