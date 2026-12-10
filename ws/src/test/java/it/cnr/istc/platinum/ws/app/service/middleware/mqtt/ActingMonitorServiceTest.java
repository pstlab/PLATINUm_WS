package it.cnr.istc.platinum.ws.app.service.middleware.mqtt;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.eclipse.paho.client.mqttv3.*;
import org.junit.jupiter.api.*;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import java.nio.charset.StandardCharsets;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ActingMonitorServiceTest {
    ActingMonitorService monitor;
    MqttClient client;
    ObjectMapper json = new ObjectMapper();
    @BeforeEach void setup() {
        monitor = new ActingMonitorService();
        client = mock(MqttClient.class);
        ReflectionTestUtils.setField(monitor, "dispatchTopic", "dispatch");
        ReflectionTestUtils.setField(monitor, "feedbackTopic", "feedback");
        ReflectionTestUtils.setField(monitor, "client", client);
        ReflectionTestUtils.setField(monitor, "connected", true);
    }
    @AfterEach void close() { monitor.stop(); }
    void receive(String topic, String payload, boolean retained) {
        MqttMessage message = new MqttMessage(payload.getBytes(StandardCharsets.UTF_8));
        message.setRetained(retained);
        monitor.messageArrived(topic, message);
    }
    @Test void tracksLiveDispatchAndMatchingFeedbackOnly() {
        receive("dispatch", "{\"tokenId\":7}", true);
        assertTrue(monitor.snapshot().path("pending").isNull());
        receive("dispatch", "{\"tokenId\":8}", false);
        receive("feedback", "{\"tokenId\":9,\"code\":0}", false);
        assertEquals("8", monitor.snapshot().path("pending").path("tokenId").asText());
        receive("feedback", "{\"tokenId\":8,\"code\":4294967296}", false);
        assertFalse(monitor.snapshot().path("pending").isNull());
        receive("feedback", "{\"tokenId\":8,\"code\":0}", false);
        assertTrue(monitor.snapshot().path("pending").isNull());
        receive("dispatch", "{\"tokenId\":8}", false);
        assertTrue(monitor.snapshot().path("pending").isNull());
    }
    @Test void publishesExactLongIdAndRejectsDuplicateOrStaleFeedback() throws Exception {
        receive("dispatch", "{\"tokenId\":9223372036854775807}", false);
        long sequence = monitor.snapshot().path("pending").path("sequence").longValue();
        var request = json.createObjectNode().put("sequence", sequence).put("code", 2);
        var result = monitor.sendFeedback(request);
        assertEquals(Long.MAX_VALUE, result.path("feedback").path("tokenId").longValue());
        verify(client).publish(eq("feedback"), argThat(message -> !message.isRetained() && message.getQos() == 1
                && new String(message.getPayload(), StandardCharsets.UTF_8).equals("{\"tokenId\":9223372036854775807,\"code\":2}")));
        assertThrows(ResponseStatusException.class, () -> monitor.sendFeedback(request));
        receive("dispatch", "{\"tokenId\":12}", false);
        assertThrows(ResponseStatusException.class, () -> monitor.sendFeedback(request));
    }
    @Test void rejectsBadCodesAndDisconnectsInvalidateTargets() {
        receive("dispatch", "{\"tokenId\":2}", false);
        var request = json.createObjectNode().put("sequence", 1).put("code", 3);
        assertThrows(ResponseStatusException.class, () -> monitor.sendFeedback(request));
        monitor.connectionLost(new Exception());
        assertTrue(monitor.snapshot().path("pending").isNull());
        assertFalse(monitor.snapshot().path("connected").booleanValue());
        request.put("code", 0);
        assertThrows(ResponseStatusException.class, () -> monitor.sendFeedback(request));
    }
    @Test void boundsHistoryAndHandlesMalformedMessages() {
        for (int i=0; i<120; i++) receive("feedback", "not json", false);
        assertEquals(100, monitor.snapshot().path("feedbacks").size());
        receive("dispatch", "{\"tokenId\":1}", false);
        receive("dispatch", "invalid", false);
        assertTrue(monitor.snapshot().path("pending").isNull());
    }
    @Test void publishFailureDoesNotLeaveRetryableTarget() throws Exception {
        receive("dispatch", "{\"tokenId\":1}", false);
        doThrow(new MqttException(0)).when(client).publish(eq("feedback"), any(MqttMessage.class));
        assertThrows(ResponseStatusException.class, () -> monitor.sendFeedback(json.createObjectNode().put("sequence", 1).put("code", 0)));
        assertTrue(monitor.snapshot().path("pending").isNull());
        assertFalse(monitor.snapshot().path("publishing").booleanValue());
    }
@Test void exposesBrokerAddressWithoutCredentials() {
    ReflectionTestUtils.setField(monitor, "uri", "tcp://secret:password@192.0.2.10:1883");
    var snapshot = monitor.snapshot();
    assertEquals("192.0.2.10", snapshot.path("brokerHost").asText());
    assertEquals(1883, snapshot.path("brokerPort").asInt());
    assertFalse(snapshot.toString().contains("password"));
}
    @Test void newSessionClearsBothFeedsAndAcceptsReusedCommandId() {
        receive("dispatch", "{\"tokenId\":0,\"predicate\":\"old\"}", false);
        long oldSequence = monitor.snapshot().path("pending").path("sequence").asLong();
        receive("feedback", "{\"tokenId\":0,\"code\":0}", false);
        monitor.resetSession();
        assertTrue(monitor.snapshot().path("dispatches").isEmpty());
        assertTrue(monitor.snapshot().path("feedbacks").isEmpty());
        assertTrue(monitor.snapshot().path("pending").isNull());

        receive("feedback", "{\"tokenId\":0,\"code\":0}", false);
        receive("dispatch", "{\"tokenId\":0,\"predicate\":\"new\"}", false);
        var snapshot = monitor.snapshot();
        assertTrue(snapshot.path("pending").path("sequence").asLong() > oldSequence);
        assertFalse(snapshot.path("feedbacks").get(0).has("commandPayload"));
    }

    @Test void manualClearPreservesPendingTargetAndFeedbackCorrelation() {
        receive("dispatch", "{\"tokenId\":0,\"predicate\":\"move\"}", false);
        monitor.clearHistory("dispatches");
        assertTrue(monitor.snapshot().path("dispatches").isEmpty());
        assertFalse(monitor.snapshot().path("pending").isNull());
        receive("feedback", "{\"tokenId\":0,\"code\":0}", false);
        assertTrue(monitor.snapshot().path("feedbacks").get(0).path("commandPayload").asText().contains("move"));
        monitor.clearHistory("feedbacks");
        assertTrue(monitor.snapshot().path("feedbacks").isEmpty());
        receive("dispatch", "{\"tokenId\":0}", false);
        assertTrue(monitor.snapshot().path("pending").isNull());
    }
}
