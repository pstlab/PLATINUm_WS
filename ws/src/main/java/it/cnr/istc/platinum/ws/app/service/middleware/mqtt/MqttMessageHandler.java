package it.cnr.istc.platinum.ws.app.service.middleware.mqtt;

import java.io.IOException;
import java.util.concurrent.LinkedBlockingQueue;

import org.slf4j.*;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;

import it.cnr.istc.platinum.ws.app.WsAppContext;
import it.cnr.istc.platinum.ws.app.service.middleware.mqtt.platform.MqttPlatformProxy;
import it.cnr.istc.pst.platinum.control.lang.AgentTaskDescription;
import it.cnr.istc.pst.platinum.control.lang.PlatformFeedback;
import it.cnr.istc.pst.platinum.control.lang.PlatformObservation;

import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;


/**
 * Abstract class encapsulating the logic for connecting to the broker service to send and receive messages
 */
public abstract class MqttMessageHandler<T extends Object> implements Runnable {

    protected static final Logger logger = LoggerFactory.getLogger(MqttMessageHandler.class);

    private String topic;                               // topic to listen
    private Thread process;                             // background thread hearing from the topic
    private MqttBrokerService broker;                   // the broker encapsulating the middleware
    private LinkedBlockingQueue<MqttMessage> queue;     // message buffer

    protected JsonMappingService mapper;
    protected MqttPlatformProxy proxy;                  // reference to the platform proxy
    
    /**
     * 
     */
    protected MqttMessageHandler() {
        this.queue = new LinkedBlockingQueue<>();
        this.broker = WsAppContext.getBean(MqttBrokerService.class);
        this.mapper = WsAppContext.getBean(JsonMappingService.class);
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
     * @param msg
     * @return
     */
    public boolean enqueue(MqttMessage msg) {
        return this.queue.offer(msg);
    }


    /**
     * 
     * @return
     */
    public MqttMessage get() throws InterruptedException {
        return this.queue.take();
    }

    /**
     * 
     */
    public void clear() {
        this.queue.clear();
    }


     /**
     * 
     */
    public void start() {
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
    public void stop() throws InterruptedException {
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
                    logger.info("Subscription to topic [" + this.topic + "]");
                }

                /* For quick test only

                    try {

                        
                        // test publishing
                        broker.testPublish("mqtt/test");
                        Thread.sleep(1000);
                        
                    } catch (MqttException ex) {
                        logger.info(">>>> " + ex.getMessage());
                    }
                */

                // wait for a feedback through the broker (blocking request)
                MqttMessage msg = this.get();
                // handle message and get platform notification
                T pNotif = this.handle(msg);
                // check notification type
                if (pNotif instanceof PlatformFeedback) {
                    // send notification to the platform
                    this.proxy.notify((PlatformFeedback) pNotif);               

                } else if (pNotif instanceof AgentTaskDescription) {
                    // send goal notification
                    this.proxy.notify((AgentTaskDescription) pNotif);

                } else if (pNotif instanceof PlatformObservation) {
                    // send platform observation notification
                    this.proxy.notify((PlatformObservation<?>) pNotif);

                } else {
                    // unknown notification type
                    logger.warn("Unknown platform notification from MQTT message:\n" + msg + "\n... ignoring notification [" + pNotif + "]");
                }
                
            } catch (IOException ex) {
                logger.warn("Error while parsing JSON strcuture from the received message\n" + ex.getMessage());
                running = true;
                subscribed = true;

            } catch (MqttException ex)  {
                logger.info("Error while subscribing to topic [" + this.topic +"]");
                running = true;
                subscribed = false;

            } catch (InterruptedException ex) {
                logger.info("Topic listener interrupted..");
                running = false;
                subscribed = false;
            }
        }
    }

    /**
     * 
     * @param msg
     * @return
     * @throws JsonMappingException
     * @throws IOException
     */
    protected abstract T handle(MqttMessage msg) throws JsonMappingException, IOException;

}
