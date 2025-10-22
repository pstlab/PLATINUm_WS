package it.cnr.istc.platinum.ws.app.service.middleware.mqtt.platform;

import org.slf4j.*;
import org.springframework.beans.factory.annotation.Autowired;

import it.cnr.istc.platinum.ws.app.service.ex.CommandMqttPublisherException;
import it.cnr.istc.platinum.ws.app.service.middleware.mqtt.MqttBrokerService;
import it.cnr.istc.pst.platinum.control.lang.PlatformCommand;

/**
 * 
 */
public class MqttCommandPublisher {

    private static final Logger logger = LoggerFactory.getLogger(MqttCommandPublisher.class);

    @Autowired
	private MqttBrokerService broker;

    private MqttPlatformProxy proxy;        // reference to the platform proxy
    private String topic;

    /**
     * 
     * @param proxy
     * @param topic
     */
    protected MqttCommandPublisher(MqttPlatformProxy proxy, String topic) {
        this.proxy = proxy;
        this.topic = topic;

        logger.info("Publisher createde for topic " + topic);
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

        // TODO

    }

}
