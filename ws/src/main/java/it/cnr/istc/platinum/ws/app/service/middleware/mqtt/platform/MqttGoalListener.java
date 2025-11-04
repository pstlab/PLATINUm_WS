package it.cnr.istc.platinum.ws.app.service.middleware.mqtt.platform;

import org.slf4j.*;
import it.cnr.istc.platinum.ws.app.service.middleware.mqtt.MqttBrokerService;

/**
 * 
 */
public class MqttGoalListener {

    private static final Logger logger = LoggerFactory.getLogger(MqttGoalListener.class);

	private MqttPlatformProxy proxy;        // reference to the platform proxy
    private MqttBrokerService broker;       // reference to the broker
    private String topic;                   // topic to listen

    private Thread process;

    /**
     * 
     * @param proxy
     * @param broker
     * @param topic
     */
    protected MqttGoalListener(MqttPlatformProxy proxy, MqttBrokerService broker, String topic) {

        // set reference to proxy
        this.proxy = proxy;
        // set broker 
        this.broker = broker;
        // set topic 
        this.topic = topic;
        // initialize process
        this.process = new Thread(new Runnable() {

            /**
             * 
             */
            @Override
            public void run() {
                // running flag
                boolean running = true;
                // run until not interrupted
                while (running) {
                    try {

                        logger.info("Goal listener running on topic " + topic);

                        // TODO wait for a feedback through the broker

                        // unmarshal goal from JSON to task description

                        Thread.sleep(10000);

                    } catch (InterruptedException ex) {
                        running = false;
                    }
                }
            }
        });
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

}
