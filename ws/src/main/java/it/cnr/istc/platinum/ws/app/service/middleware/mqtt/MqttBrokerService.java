package it.cnr.istc.platinum.ws.app.service.middleware.mqtt;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;

import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import it.cnr.istc.pst.platinum.ai.framework.microkernel.lang.plan.SolutionPlan;
import it.cnr.istc.pst.platinum.control.lang.PlatformCommand;


/**
 * 
 */
@Service
public class MqttBrokerService implements MqttCallback {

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
    private String topicSynthesis;                          // topic where to publish plans

    @Value("${service.mqtt.topic.acting.goal}")
    private String topicGoal;                               // topic where to wait for input acting goals

    @Value("${service.mqtt.topic.acting.dispatch}")
    private String topicDispatch;                           // topic where to dispatch comands for execution

    @Value("${service.mqtt.topic.acting.feedback}")
    private String topicFeedback;                                                   // topic where to wait for comamnd execution feedback

    @Autowired
	private JsonMappingService mapper;                                              // service dealing with object mapping

    private MqttClient client;
    private ConcurrentHashMap<String, LinkedBlockingQueue<MqttMessageHandler>> topic2handlers; // map between topics and subscribers 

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
    public String getTopicSynthesis() {
        return topicSynthesis;
    }

    /**
     * 
     * @throws MqttException
     */
    protected synchronized void connect() throws MqttException {

        // check if a client must be set  and publish flag
        if (this.client == null && this.pFlag.trim().equalsIgnoreCase("yes")) {
            // create client instance
            this.client = new MqttClient(uri, "PLATINUm_WS");

            // set connection options
            MqttConnectOptions options = new MqttConnectOptions();
            options.setAutomaticReconnect(true);
            options.setCleanSession(true);
            options.setConnectionTimeout(10);

            // set authentication
            options.setUserName(user);
            options.setPassword(passwd.toCharArray());

            // set client callbacks reference
            client.setCallback(this);
            // connect to the broker
            client.connect(options);
            logger.info("MQTT Broker connected and subscribed with authentication.");

        } else {

            logger.info("MQTT connection already established");
        }
    }

    /**
     * 
     * @throws MqttException
     */
    protected synchronized void disconnect() {

        // check if a connection has been established
        if (this.client != null) {

            try {

                // close connection and release resources
                this.client.disconnect();               
                this.client.close();
                logger.info("MQTT connection closed");

            }  catch (MqttException ex) {
                logger.warn("Error disconnecting MQTT broker: " + ex.getMessage());
            
            } finally {
                // clear variable
                this.client = null;
            }

        } else {
            logger.info("No MQTT connection active");
        }

    }

    /**
     * 
     * @param topic
     * @throws MqttException
     */
    public synchronized void testPublish(String topic) throws MqttException {
        
        // check client connection
        if (this.client == null) {
            // establish a connection 
            this.connect();
        }

        ObjectNode node = this.mapper.createObjectNode();
        node.put("test", "Ok");
        String payload = node.toPrettyString();

        // create mqtt message with paylod
        MqttMessage message = new MqttMessage(payload.getBytes());
        message.setQos(1);
        client.publish(topic, message);
        logger.info("[Test] Publish on topic \"" + topic + "\" successful");

    }

    /**
     * 
     * @param topic
     * @param plan
     * @throws IOException
     * @throws MqttException
     */
    public synchronized void publish(String topic, SolutionPlan plan) throws IOException, MqttException {
        
        // check client connection
        if (this.client == null) {
            // establish a connection 
            this.connect();
        }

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
    public synchronized void publish(String topic, PlatformCommand cmd) throws IOException, MqttException {

        // check client connection
        if (this.client == null) {
            // establish a connection 
            this.connect();
        }

        try {

            // check if publishing flag is active
            if (this.pFlag.trim().equalsIgnoreCase("yes")) {

                // map the plan structure to a JSON structure
                JsonNode node = this.mapper.cmd2json(cmd);
                // create a pretty formatted JSON string
                String payload = node.toPrettyString();

                // create mqtt message with paylod
                MqttMessage message = new MqttMessage(payload.getBytes());
                message.setQos(1);
                client.publish(topic, message);
                logger.info("Platform command published to \"" + topic + "\"");
            

            } else {
                logger.debug("Broker publishing is disabled, check application.properties");
            }

        } 
        finally {

            // disconnect after publishing
            this.disconnect();
        }
    }


    /**
     * 
     * @param topic
     * @param subscriber
     * @throws MqttException
     */
    public synchronized void subscribe(String topic, MqttMessageHandler subscriber) throws MqttException  {

        // check client connection
        if (this.client == null) {
            // establish a connection 
            this.connect();
        }

        // add subscriber to the queue
        if (!this.topic2handlers.containsKey(topic)) {
            this.topic2handlers.put(topic, new LinkedBlockingQueue<MqttMessageHandler>());
        }

        // add subscriber
        this.topic2handlers.get(topic).offer(subscriber);
        // actually subscribe the MQTT client to the topic 
        this.client.subscribe(topic);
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
        logger.warn("MQTT Connection lost: " + cause.getMessage());

        // disconnect and clear the client
        this.disconnect();

        // TODO: restore connection and subscriptions
    }

    /**
     * Distributed a received message to the subscribed handlers
     */
    @Override
    public void messageArrived(String topic, MqttMessage message) {
        logger.info("Received on topic [" + topic + "]: " + message);
        // distribute the message over all knonw interested subscribers
        for (MqttMessageHandler handler : this.topic2handlers.get(topic)) {
            // enque message
            handler.enqueue(message);
        }

        logger.debug("Message received from topic [" + topic + "] distributed among subscribers");
    }

}
