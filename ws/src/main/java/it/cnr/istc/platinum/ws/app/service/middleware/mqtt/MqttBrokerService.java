package it.cnr.istc.platinum.ws.app.service.middleware.mqtt;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;

import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;

import it.cnr.istc.pst.platinum.ai.framework.microkernel.lang.plan.SolutionPlan;
import it.cnr.istc.pst.platinum.control.lang.PlatformCommand;
import jakarta.annotation.PreDestroy;


/**
 * 
 */
@Service
public class MqttBrokerService implements MqttCallbackExtended {

    @Autowired private it.cnr.istc.platinum.ws.app.service.analytics.Analytics analytics;

    private static final Logger logger = LoggerFactory.getLogger(MqttBrokerService.class);

    @Value("${service.mqtt.broker.uri}")
	private String uri;

    @Value("${service.mqtt.broker.user}")
	private String user;

    @Value("${service.mqtt.broker.passwd}")
	private String passwd;

    @Value("${service.mqtt.broker.publish}")
    private String pFlag;

    @Value("${service.mqtt.topic.plan}")
    private String topicSynthesis;                                                                  // topic where to publish plans

    @Autowired
	private JsonMappingService mapper;                                                              // service dealing with object mapping

    private static volatile MqttClient client;                                                               // static reference to client
    private ConcurrentHashMap<String, LinkedBlockingQueue<MqttMessageHandler<?>>> topic2handlers;   // map between topics and subscribers 

    /**
     * 
     */
    public MqttBrokerService() {
        // initialize the client
        client = null;
        // set the map associating topics with subscribers
        this.topic2handlers = new ConcurrentHashMap<>();
    }

    /**
     * 
     * @return
     */
    public org.bson.Document diagnostics() {
        var address = java.net.URI.create(uri);
        MqttClient current = client;
        boolean enabled = "yes".equalsIgnoreCase(pFlag.trim());
        return new org.bson.Document("brokerHost", address.getHost())
            .append("brokerPort", address.getPort())
            .append("brokerConnected", current != null && current.isConnected())
            .append("brokerEnabled", enabled);
    }

    public String getTopicSynthesis() {
        return topicSynthesis;
    }

    /**
     * 
     * @return
     * @throws MqttException
     */
    public boolean connect() throws MqttException {

        // connection flag
        boolean connected = false;
        // check if a client must be set  and publish flag
        if (client == null && this.pFlag.trim().equalsIgnoreCase("yes")) {
            // create client instance
            client = new MqttClient(uri, "PLATINUm_WS_" + java.util.UUID.randomUUID());

            // set connection options
            MqttConnectOptions options = new MqttConnectOptions();
            options.setAutomaticReconnect(true);
            options.setCleanSession(true);
            options.setConnectionTimeout(10);
            options.setKeepAliveInterval(30);

            // set authentication
            options.setUserName(user);
            options.setPassword(passwd.toCharArray());

            // set client callbacks reference
            client.setCallback(this);
            // connect to the broker
            try {
                client.connect(options);
            } catch (MqttException failure) {
                // Release the failed client so a later attempt can use the configured broker.
                disconnect();
                throw failure;
            }
            logger.info("MQTT broker connected at {}", client.getServerURI());
            // connection established
            connected = true;

        } else {
            logger.debug("MQTT connection already established or not necessary (check application properties)");
        }

        // get flag
        return connected;
    }

    /**
     * 
     */
    @PreDestroy
    protected void shutdown() {
        disconnect();
    }

    /**
     * 
     * @throws MqttException
     */
    public void disconnect() {

        // check if a connection has been established
        if (client != null) {

            try {

                // close connection and release resources
                if (client.isConnected()) {
                    client.disconnect();
                }
                
                client.close();
                logger.info("MQTT connection closed");

            }  catch (MqttException ex) {
                logger.warn("Error disconnecting MQTT broker: " + ex.getMessage());
            
            } finally {
                // clear variable
                client = null;
            }

        } else {
            logger.info("No MQTT connection active");
        }

    }

    /**
     * 
     * @param topic
     * @param plan
     * @throws IOException
     * @throws MqttException
     */
    public void publish(String topic, SolutionPlan plan) 
        throws IOException, MqttException {
        
        // check if publishing flag is active
        if (this.pFlag.trim().equalsIgnoreCase("yes")) {

            // map the plan structure to a JSON structure
            JsonNode node = this.mapper.plan2json(plan);
            // create a pretty formatted JSON string
            String payload = node.toPrettyString();

            // create mqtt message with paylod
            MqttMessage message = new MqttMessage(payload.getBytes());
            message.setQos(1);
            client.publish(topic, message);
            logger.info("Plan published to \"" + topic + "\"");
        

        } else {
            logger.debug("Broker publishing is disabled, check application.properties");
        }
    }


    /**
     * 
     * @param topic
     * @param cmd
     * @throws IOException
     * @throws MqttException
     */
    public void publish(String topic, PlatformCommand cmd) throws IOException, MqttException {
        
        // check if publishing flag is active
        if (this.pFlag.trim().equalsIgnoreCase("yes")) {

            // map the plan structure to a JSON structure
            JsonNode node = this.mapper.cmd2json(cmd);
            // create a pretty formatted JSON string
            String payload = node.toPrettyString();

            // create mqtt message with paylod
            MqttMessage message = new MqttMessage(payload.getBytes());
            message.setQos(1);
            String session = it.cnr.istc.platinum.ws.app.service.middleware.mqtt.platform.MqttPlatformProxy.PUBLISH_SESSION.get();
            if (analytics != null && session != null) analytics.record("acting", session, "MQTT_PUBLISH_STARTED",
                new org.bson.Document("topic", topic).append("commandId", cmd.getId()).append("json", payload), new org.bson.Document());
            client.publish(topic, message);
            if (analytics != null && session != null) analytics.record("acting", session, "MQTT_PUBLISH_ACKNOWLEDGED",
                new org.bson.Document("topic", topic).append("commandId", cmd.getId()), new org.bson.Document());
            logger.info("Platform command published to \"" + topic + "\""); 

        } else {
            logger.debug("Broker publishing is disabled, check application.properties");
        }
    }


    /**
     * 
     * @param topic
     * @param subscriber
     * @throws MqttException
     */
    public void subscribe(String topic, MqttMessageHandler<?> subscriber) throws MqttException  {
        
        // add subscriber to the queue
        if (!this.topic2handlers.containsKey(topic)) {
            this.topic2handlers.put(topic, new LinkedBlockingQueue<MqttMessageHandler<?>>());
        }

        // add subscriber
        this.topic2handlers.get(topic).offer(subscriber);
        // actually subscribe the MQTT client to the topic 
        client.subscribe(topic);
    }

    /**
     * 
     */
    @Override
    public void deliveryComplete(IMqttDeliveryToken token) {
        // Just to keep track of the delivery
        logger.debug("Message successfully delivered on topics: " + token.getTopics().toString());
    }

    /**
     * 
     * @param cause
     */
    @Override
    public void connectionLost(Throwable cause) {
          logger.warn("MQTT connection lost", cause);
    }

    /**
     * 
     */
    @Override
    public void connectComplete(boolean reconnect, String serverURI) {

        //restore subscriptions to topics
        for (String t : this.topic2handlers.keySet()) {
            try {

                client.subscribe(t);
                logger.warn("Restored subscription to topic [" + t + "]");

            } catch (MqttException ex) {
                logger.error("Error restoring subscriptions to topic [" + t + "]:\n" + ex.getMessage());
            }
        }
    }

    /**
     * Distributed a received message to the subscribed handlers
     */
    @Override
    public void messageArrived(String topic, MqttMessage message) {
        logger.info("Received on topic [" + topic + "]: " + message);
        // distribute the message over all knonw interested subscribers
        for (MqttMessageHandler<?> handler : this.topic2handlers.get(topic)) {
            // enque message
            handler.enqueue(message);
        }

        logger.debug("Message received from topic [" + topic + "] distributed among subscribers");
    }

}
