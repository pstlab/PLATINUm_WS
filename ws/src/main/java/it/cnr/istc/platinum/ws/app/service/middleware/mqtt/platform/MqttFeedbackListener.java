package it.cnr.istc.platinum.ws.app.service.middleware.mqtt.platform;

import java.io.IOException;
import java.util.Arrays;

import org.eclipse.paho.client.mqttv3.MqttMessage;


import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.JsonNode;

import it.cnr.istc.platinum.ws.app.service.middleware.mqtt.MqttMessageHandler;
import it.cnr.istc.pst.platinum.control.lang.PlatformCommand;
import it.cnr.istc.pst.platinum.control.lang.PlatformFeedback;
import it.cnr.istc.pst.platinum.control.lang.PlatformFeedbackType;

/**
 * 
 */
public class MqttFeedbackListener extends MqttMessageHandler<PlatformFeedback> {

    // mapping message codes to feedabck types
    private static final PlatformFeedbackType[] RESULT = new PlatformFeedbackType[] {

            PlatformFeedbackType.SUCCESS,               // message code: 0 - action execution successfully completed

            PlatformFeedbackType.FAILURE,               // message code: 1 - action execution failure

            PlatformFeedbackType.INTERRUPTED            // message code: 2 - action execution interrupted
    };

    /**
     * 
     */
    protected MqttFeedbackListener() {
        super();
    }

    /**
     * 
     */
    @Override
    protected PlatformFeedback handle(MqttMessage msg) throws JsonMappingException, IOException {

        // get mesage payload
        String payload = new String(msg.getPayload());
        // handle feedback message
        logger.info("Feedback message received on topic [" + this.getTopic() + "]:\n" + payload + "\n");
        // parse payload as a JSON object
        JsonNode json = this.mapper.parse(payload);

        if (json == null || !json.path("tokenId").isIntegralNumber() || !json.path("tokenId").canConvertToLong()
                || !json.path("code").isIntegralNumber() || !json.path("code").canConvertToInt()
                || json.path("code").asInt() < 0 || json.path("code").asInt() >= RESULT.length) {
            throw new IOException("Expected an integer tokenId and a valid feedback code");
        }

        // get token ID to retrieve the dispatched command
        long cmdId = json.get("tokenId").asLong();
        int code = json.get("code").asInt();
        // retrieve dispatched command
        PlatformCommand cmd = this.proxy.getDispatchedCommand(cmdId);
        // check retrieved command
        if (cmd == null) {
            // no command found
            logger.warn("No dispatched command found for token ID ["  + cmdId + "]");
            throw new IOException("No dispatched command found for token ID ["  + json.get("tokenId") + "]");
        }

        // prepare platform feedback objct
        PlatformFeedback feedback = new PlatformFeedback(
            cmdId, 
            cmd, 
            RESULT[code]);

        // log feedback information
        logger.info("Received feedback about dispatched command:\n" +
            "- Command ID: " + cmd.getId() + "\n" +
            "- Task name: " + cmd.getName() + "\n" +
            "- Task parameters: " + Arrays.asList(cmd.getParamValues()) + "\n" +
            "- Feedback: " + feedback + "\n");
            
        // return command execution feedback
        return feedback;
    }
}
