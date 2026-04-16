package it.cnr.istc.platinum.ws.app.service.middleware.mqtt.platform;

import java.io.IOException;

import org.eclipse.paho.client.mqttv3.MqttException;
import org.slf4j.*;

import it.cnr.istc.platinum.ws.app.WsAppContext;
import it.cnr.istc.platinum.ws.app.service.ex.CommandMqttPublisherException;
import it.cnr.istc.platinum.ws.app.service.middleware.mqtt.MqttBrokerService;
import it.cnr.istc.pst.platinum.control.lang.PlatformCommand;

/**
 * 
 */
public class MqttCommandPublisher {

    private static final Logger logger = LoggerFactory.getLogger(MqttCommandPublisher.class);

	private MqttBrokerService broker;           // the broker encapsulating the middleware

    private String topic;                       // associated publishing topic

    /**
     * 
     */
    protected MqttCommandPublisher() {
        this.broker = WsAppContext.getBean(MqttBrokerService.class);
    }

    /**
     * 
     * @param topic
     */
    public void setTopic(String topic) {
        this.topic = topic;
        logger.info("Set publisher topic " + topic + "");
    }
    
    /**
     * 
     * @return
     */
    public String getTopic() {
        return topic;
    }

    /**
     * 
     * @param cmd
     * @throws CommandMqttPublisherException
     */
    public void publish(PlatformCommand cmd) throws CommandMqttPublisherException {

        try {
            
            // simply publish message throug the broker
            this.broker.publish(this.topic, cmd);

        } catch (IOException | MqttException ex) {
            logger.warn("Error while publishing command (" +  cmd.getNode().getId() + ":" + cmd.getNode().getGroundSignature()  + ") through the MQTT broker\n" + ex.getMessage());
            throw new CommandMqttPublisherException(ex.getMessage());
        }   
    }
}
