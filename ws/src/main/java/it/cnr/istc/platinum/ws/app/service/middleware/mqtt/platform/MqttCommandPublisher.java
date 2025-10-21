package it.cnr.istc.platinum.ws.app.service.middleware.mqtt.platform;

import it.cnr.istc.platinum.ws.app.service.middleware.mqtt.MqttBrokerService;

/**
 * 
 */
public class MqttCommandPublisher {

    private MqttBrokerService broker;       // reference to the middleware broker
    private MqttPlatformProxy proxy;        // reference to the platform proxy


    /**
     * 
     */
    protected MqttCommandPublisher(MqttPlatformProxy proxy) {
        this.proxy = proxy;
    }


}
