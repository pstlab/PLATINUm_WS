package it.cnr.istc.platinum.ws.app.service.middleware.mqtt.platform;

import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.slf4j.*;
import it.cnr.istc.platinum.ws.app.WsAppContext;
import it.cnr.istc.platinum.ws.app.service.middleware.mqtt.MqttBrokerService;
import it.cnr.istc.platinum.ws.app.service.middleware.mqtt.MqttMessageHandler;

/**
 * 
 */
public class MqttFeedbackListener extends MqttMessageHandler implements Runnable {

    private static final Logger logger = LoggerFactory.getLogger(MqttFeedbackListener.class);

	private MqttBrokerService broker;       // the broker encapsulating the middleware
    
    private MqttPlatformProxy proxy;        // reference to the platform proxy
    private String topic;                   // topic to listen
    private Thread process;                 // background thread hearing from the topic

    /**
     * 
     */
    protected MqttFeedbackListener() {
        super();
        this.broker = WsAppContext.getBean(MqttBrokerService.class);
    }

    /**
     * 
     * @param proxy
     */
    public void setProxy(MqttPlatformProxy proxy) {
        this.proxy = proxy;
    }

    /**
     * 
     * @param topic
     */
    public void setTopic(String topic) {
        this.topic = topic;
        logger.info("Feedback listener set to " + topic + "");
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
     */
    protected void start() {
        // check process
        if (this.process == null) {
            // create thread 
            this.process = new Thread(this);
        }

        // check if already running
        if (!this.process.isAlive()) {
            this.process.start();
        }
    }

    /**
     * 
     * @throws InterruptedException
     */
    protected void stop() throws InterruptedException {
        if (this.process.isAlive()) {
            this.process.interrupt();
            this.process.join();
        }
    }

    /**
     * 
     */
    @Override
    public void run() {
        // running flag
        boolean running = true;
        boolean subscribed = false;
        // run until not interrupted
        while (running) {

            try {

                // check subscribed flag
                if (!subscribed) {
                    // wait a bit before subscribing (in case of multiple attempts)
                    Thread.sleep(500);
                    // subscribe broker to topic
                    this.broker.subscribe(this.topic, this);
                    subscribed = true;
                    logger.info("Feedback listener subscribed to topic [" + this.topic + "]");
                }

                // wait for a feedback through the broker (blocking request)
                MqttMessage msg = this.get();
                logger.info("Feedback message received\n" + msg);

                // TODO: handle the message

                
            } catch (MqttException ex)  {
                logger.info("Error while subscribing listener to topic [" + this.topic +"]");
                running = true;
                subscribed = false;
            }
            catch (InterruptedException ex) {
                logger.info("Topic listener interrupted..");
                running = false;
                subscribed = false;
            }
        }
    }
}
