package it.cnr.istc.platinum.ws.app;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;
import org.springframework.web.bind.annotation.RequestMapping;


/**
 * 
 */
@SpringBootApplication
@EnableMongoRepositories
public class PlatinumWsApp implements ErrorController {

	@Value("${planner.platinum.home}")
	private String platinumHome;						// home folder of the planning engine

	//	@Autowired
	//	private TripRequestRepository reqRepo;				// mongoDB repo for received requests

    /*
	 * 
	 */
	public static void main(String[] args) {
		SpringApplication.run(PlatinumWsApp.class, args);
	}    


    /**
	 * 
	 * @return
	 */
	@RequestMapping("/error")
	public String error() {
		// return general message
        return "OPS! Invalid or missing request parameters!";
	}
}
