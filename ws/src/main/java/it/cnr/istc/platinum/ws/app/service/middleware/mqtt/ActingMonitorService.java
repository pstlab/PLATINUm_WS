package it.cnr.istc.platinum.ws.app.service.middleware.mqtt;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.UUID;
import java.util.concurrent.*;
import org.eclipse.paho.client.mqttv3.*;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/** Independent, bounded MQTT monitor. Browsers poll snapshots; credentials stay here. */
@Service
public class ActingMonitorService implements MqttCallback {
    @Value("${service.mqtt.broker.uri}") private String uri;
    @Value("${service.mqtt.broker.user:}") private String user;
    @Value("${service.mqtt.broker.passwd:}") private String password;
    @Value("${service.acting.monitor.dispatch-topic:planner/triffid/robot/dispatch}") private String dispatchTopic;
    @Value("${service.acting.monitor.feedback-topic:planner/triffid/robot/feedback}") private String feedbackTopic;
    private final ObjectMapper json = new ObjectMapper();
    private final Deque<ObjectNode> dispatches = new ArrayDeque<>(), feedbacks = new ArrayDeque<>();
    private final ExecutorService publisher = Executors.newSingleThreadExecutor();
    private final ScheduledExecutorService worker = Executors.newSingleThreadScheduledExecutor();
    private volatile MqttClient client;
    private volatile boolean connected, closed;
    private volatile String error = "Waiting for monitor connection";
    private volatile long lastViewer;
    private long sequence;
    // Separate correlation from the visible feed so clearing it cannot reopen an answered command.
    private final java.util.LinkedHashMap<String, ObjectNode> recentCommands = new java.util.LinkedHashMap<>();
    private ObjectNode pending;
    private boolean publishing;

    @PostConstruct public void start() { worker.scheduleWithFixedDelay(this::maintain, 0, 5, TimeUnit.SECONDS); }

    private void maintain() {
        if (closed) return;
        if (lastViewer == 0 || System.nanoTime() - lastViewer > TimeUnit.SECONDS.toNanos(60)) {
            disconnect();
            return;
        }
        if (connected) return;
        try {
            if (dispatchTopic.isBlank() || feedbackTopic.isBlank() || dispatchTopic.equals(feedbackTopic)
                    || dispatchTopic.matches(".*[+#].*") || feedbackTopic.matches(".*[+#].*")) {
                error = "Configure two distinct, exact monitor topics (no wildcards)";
                return;
            }
            disconnect();
            MqttClient next = new MqttClient(uri, "PLATINUm_monitor_" + UUID.randomUUID(), new MemoryPersistence());
            client = next;
            next.setTimeToWait(5000);
            next.setCallback(this);
            MqttConnectOptions options = new MqttConnectOptions();
            options.setCleanSession(true);
            options.setConnectionTimeout(5);
            options.setKeepAliveInterval(20);
            if (!user.isBlank()) { options.setUserName(user); options.setPassword(password.toCharArray()); }
            next.connect(options);
            if (closed) { disconnect(); return; }
            next.subscribe(new String[]{dispatchTopic, feedbackTopic}, new int[]{1, 1});
            if (closed) { disconnect(); return; }
            connected = true;
            error = null;
        } catch (Exception ex) { connected = false; error = "MQTT connection/subscription failed; retrying"; }
    }

    private void disconnect() {
        connected = false;
        synchronized (this) { pending = null; }
        MqttClient old = client;
        client = null;
        if (old != null) {
            try { if (old.isConnected()) old.disconnect(1000); } catch (MqttException ignored) { }
            try { old.close(); } catch (MqttException ignored) { }
        }
    }

    public synchronized void resetSession() {
        dispatches.clear();
        feedbacks.clear();
        recentCommands.clear();
        pending = null;
    }

    public synchronized void clearHistory(String feed) {
        switch (feed) {
            case "dispatches" -> dispatches.clear();
            case "feedbacks" -> feedbacks.clear();
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown monitor feed");
        }
    }

    public synchronized void clearPending() { pending = null; }

    public synchronized ObjectNode snapshot() {
        lastViewer = System.nanoTime();
        ObjectNode result = json.createObjectNode();
        result.put("connected", connected);
// Expose only address information, never credentials embedded in a URI.
try {
    var address = java.net.URI.create(uri);
    result.put("brokerHost", address.getHost());
    result.put("brokerPort", address.getPort());
    result.put("brokerTransport", address.getScheme());
} catch (Exception ex) { result.put("brokerHost", "Unavailable"); }

        result.put("error", error);
        result.put("dispatchTopic", dispatchTopic);
        result.put("feedbackTopic", feedbackTopic);
        result.set("dispatches", json.valueToTree(dispatches));
        result.set("feedbacks", json.valueToTree(feedbacks));
        result.set("pending", pending == null ? null : pending.deepCopy());
        result.put("publishing", publishing);
        return result;
    }

    @Override public synchronized void messageArrived(String topic, MqttMessage message) {
        if (!topic.equals(dispatchTopic) && !topic.equals(feedbackTopic)) return;
        ObjectNode entry = json.createObjectNode();
        entry.put("sequence", ++sequence);
        entry.put("receivedAt", Instant.now().toString());
        entry.put("topic", topic);
        entry.put("retained", message.isRetained());
        byte[] bytes = message.getPayload();
        // Bound memory even for oversized or non-JSON broker traffic.
        String text = new String(bytes, 0, Math.min(bytes.length, 65536), StandardCharsets.UTF_8);
        entry.put("payload", text);
        JsonNode data = null;
        if (bytes.length <= 65536) try { data = json.readTree(text); } catch (Exception ignored) { }
        else entry.put("truncated", true);
        Deque<ObjectNode> history = topic.equals(dispatchTopic) ? dispatches : feedbacks;
        history.addFirst(entry);
        while (history.size() > 100) history.removeLast();
        if (message.isRetained()) return; // A retained command is history, never a feedback target.
        String token = tokenId(data);
        if (topic.equals(dispatchTopic)) {
            if (token == null) { pending = null; return; }
            // QoS duplicates must not reopen an already answered command.
            if (recentCommands.containsKey(token)) return;
            entry.put("tokenId", token);
            recentCommands.put(token, entry.deepCopy());
            if (recentCommands.size() > 100) recentCommands.remove(recentCommands.keySet().iterator().next());
            pending = entry.deepCopy();
        } else if (token != null && data.path("code").isIntegralNumber()
                && data.path("code").canConvertToInt() && data.path("code").asInt(-1) >= 0 && data.path("code").asInt(-1) <= 2) {
            entry.put("tokenId", token);
            ObjectNode command = recentCommands.get(token);
            if (command != null) {
                entry.put("commandPayload", command.path("payload").asText());
                entry.put("commandSequence", command.path("sequence").asLong());
            }
            if (pending != null && token.equals(pending.path("tokenId").asText())) pending = null;
        }
    }

    private String tokenId(JsonNode node) {
        if (node == null || !node.isObject()) return null;
        JsonNode id = node.path("tokenId");
        if (!id.isIntegralNumber() || !id.canConvertToLong()) return null;
        return Long.toString(id.longValue());
    }

    public ObjectNode sendFeedback(JsonNode request) {
        final ObjectNode target;
        final ObjectNode payload = json.createObjectNode();
        final MqttClient active;
        synchronized (this) {
            if (request == null || !request.path("sequence").isIntegralNumber() || !request.path("sequence").canConvertToLong()
                    || !request.path("code").isIntegralNumber() || !request.path("code").canConvertToInt()
                    || request.path("code").intValue() < 0 || request.path("code").intValue() > 2)
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Expected dispatch sequence and code 0, 1, or 2");
            if (!connected || pending == null || publishing || pending.path("sequence").longValue() != request.path("sequence").longValue())
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Dispatch changed, was answered, or monitor is disconnected; refresh before sending");
            target = pending.deepCopy();
            active = client;
            payload.put("tokenId", Long.parseLong(target.path("tokenId").asText()));
            payload.put("code", request.path("code").intValue());
            publishing = true;
        }
        try {
            // Do not hold the monitor lock while waiting for MQTT delivery callbacks.
            Future<?> send = publisher.submit(() -> {
                try {
                    MqttMessage message = new MqttMessage(payload.toString().getBytes(StandardCharsets.UTF_8));
                    message.setQos(1);
                    message.setRetained(false);
                    active.publish(feedbackTopic, message);
                } catch (MqttException ex) { throw new CompletionException(ex); }
            });
            send.get(6, TimeUnit.SECONDS);
            synchronized (this) {
                if (pending != null && pending.path("sequence").equals(target.path("sequence"))) pending = null;
            }
            ObjectNode result = json.createObjectNode();
            result.put("message", "Feedback published to broker; executive processing is asynchronous");
            result.set("feedback", payload);
            return result;
        } catch (Exception ex) {
            if (ex instanceof InterruptedException) Thread.currentThread().interrupt();
            // Delivery may have happened even if the acknowledgement was lost. Do not retry automatically.
            synchronized (this) { if (pending != null && pending.path("sequence").equals(target.path("sequence"))) pending = null; }
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Feedback delivery unconfirmed; inspect broker feedback before retrying", ex);
        } finally { synchronized (this) { publishing = false; } }
    }

    @Override public synchronized void connectionLost(Throwable cause) {
        connected = false; pending = null; error = "MQTT connection lost; retrying";
    }
    @Override public void deliveryComplete(IMqttDeliveryToken token) { }
    @PreDestroy public void stop() {
        closed = true;
        worker.shutdownNow(); publisher.shutdownNow(); disconnect();
    }
}
