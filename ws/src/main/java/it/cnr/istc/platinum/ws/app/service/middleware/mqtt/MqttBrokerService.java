package it.cnr.istc.platinum.ws.app.service.middleware.mqtt;

import java.io.IOException;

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

import it.cnr.istc.pst.platinum.ai.framework.microkernel.lang.plan.SolutionPlan;
import it.cnr.istc.pst.platinum.control.lang.PlatformCommand;


/**
 * 
 */
@Service
public class MqttBrokerService {

    private static final Logger logger = LoggerFactory.getLogger(MqttBrokerService.class);

    @Autowired
	private JsonMappingService planMapper;        // service dealing with object mapping

    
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
    private String topicFeedback;                           // topic where to wait for comamnd execution feedback


    private MqttClient client;

    /**
     * 
     */
    public MqttBrokerService() {
        // initialize the client
        client = null;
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
    protected void connect() throws MqttException {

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

            // set client callbacks
            client.setCallback(new MqttCallback() {

                    /**
                     * 
                     */
                    @Override
                    public void connectionLost(Throwable cause) {
                        logger.warn("MQTT Connection lost: " + cause.getMessage());
                    }

                    /**
                     * 
                     */
                    @Override
                    public void messageArrived(String topic, MqttMessage message) {
                        logger.info("Received on topic [" + topic + "]: " + message);
                    }

                    /**
                     * 
                     */
                    @Override
                    public void deliveryComplete(IMqttDeliveryToken token) {
                        // Optional
                        logger.info("Message successfully delivered on topics: " + token.getTopics().toString());
                    }
                });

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
    protected void disconnect() {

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
     * @param plan
     * @throws IOException
     * @throws MqttException
     */
    public void publish(String topic, SolutionPlan plan) throws IOException, MqttException {
        
        // check client connection
        if (this.client == null) {
            // establish a connection 
            this.connect();
        }

        try {

            // check if publishing flag is active
            if (this.pFlag.trim().equalsIgnoreCase("yes")) {

                // map the plan structure to a JSON structure
                JsonNode node = this.planMapper.plan2json(plan);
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
        finally {

            // disconnect after publishing
            this.disconnect();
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

        // check client connection
        if (this.client == null) {
            // establish a connection 
            this.connect();
        }

        try {

            // check if publishing flag is active
            if (this.pFlag.trim().equalsIgnoreCase("yes")) {

                // map the plan structure to a JSON structure
                JsonNode node = this.planMapper.cmd2json(cmd);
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
}
