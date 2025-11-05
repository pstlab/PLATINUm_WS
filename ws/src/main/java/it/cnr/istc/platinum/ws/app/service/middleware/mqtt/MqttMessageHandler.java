package it.cnr.istc.platinum.ws.app.service.middleware.mqtt;

import java.util.concurrent.LinkedBlockingQueue;

import org.eclipse.paho.client.mqttv3.MqttMessage;

/**
 * Abstract class encapsulating the logic for connecting to the broker service to send and receive messages
 */
public abstract class MqttMessageHandler {

    private LinkedBlockingQueue<MqttMessage> queue;

    /**
     * 
     */
    protected MqttMessageHandler() {
        this.queue = new LinkedBlockingQueue<>();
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
}
