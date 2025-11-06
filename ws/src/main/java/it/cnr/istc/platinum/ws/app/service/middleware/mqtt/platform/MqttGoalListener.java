package it.cnr.istc.platinum.ws.app.service.middleware.mqtt.platform;

import java.io.IOException;
import java.util.concurrent.atomic.AtomicLong;

import org.eclipse.paho.client.mqttv3.MqttMessage;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.JsonNode;

import it.cnr.istc.platinum.ws.app.service.middleware.mqtt.MqttMessageHandler;
import it.cnr.istc.pst.platinum.control.lang.AgentTaskDescription;

/**
 * 
 */
public class MqttGoalListener extends MqttMessageHandler<AgentTaskDescription> {

    private static final AtomicLong TASK_COUNTER = new AtomicLong(0);

    /**
     * 
     */
    protected MqttGoalListener() {
        super();
    }

    /**
     * 
     */
    @Override
    protected AgentTaskDescription handle(MqttMessage msg) throws JsonMappingException, IOException {
        // get mesage payload
        String payload = new String(msg.getPayload());
        // handle feedback message
        logger.info("Goal message received on topic [" + this.getTopic() + "]:\n" + payload + "\n");
        // parse payload as a JSON object
        JsonNode json = this.mapper.parse(payload);
        // extract AgentTaskDescription data structure from the JSON object
        AgentTaskDescription task = this.mapper.json2task(TASK_COUNTER.getAndIncrement(), json);
        // return task
        return task;
    }

}
