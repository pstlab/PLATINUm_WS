package it.cnr.istc.platinum.ws.app;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import it.cnr.istc.platinum.ws.app.service.middleware.mqtt.MqttBrokerService;

/**
 * 
 */
@SpringBootApplication
public class PlatinumWsApp {

    /*
	 * 
	 */
	public static void main(String[] args) {
		SpringApplication.run(PlatinumWsApp.class, args);
	}
}
