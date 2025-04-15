package it.cnr.istc.platinum.ws.app.api;

import java.io.IOException;

import org.slf4j.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.databind.JsonNode;

import it.cnr.istc.platinum.ws.app.PlatinumConfigurationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;


/**
 * 
 */
@RestController
@RequestMapping("/api")
@EnableMongoRepositories
public class PlatinumWsAppRestController {

    private static final Logger logger = LoggerFactory.getLogger(PlatinumWsAppRestController.class);

    @Autowired
	private PlatinumConfigurationService service;

    /**
     * Retrieve the last planned plan if any
     * 
     * @return
     * @throws IOException
     */
    @GetMapping(value= "/plan/last", produces = "application/json")
    public ResponseEntity<?> getLastPlan() throws IOException {

        // check last planned plan
        if (this.service.getSolutionPlan() != null) {
            // map plan to JSON
            JsonNode jnode = this.service.plan2json();
            // set last plan description
            return ResponseEntity.ok(jnode);
        } else {

            // empty response
            return ResponseEntity.noContent().build();
        }
    }
    

}
