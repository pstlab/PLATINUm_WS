package it.cnr.istc.platinum.ws.app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;

/**
 * 
 */
@SpringBootApplication
@EnableMongoRepositories
public class PlatinumWsApp {

    /*
	 * 
	 */
	public static void main(String[] args) {
		SpringApplication.run(PlatinumWsApp.class, args);
	}    
}
