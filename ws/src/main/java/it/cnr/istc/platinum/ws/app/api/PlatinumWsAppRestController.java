package it.cnr.istc.platinum.ws.app.api;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.slf4j.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.databind.JsonNode;

import it.cnr.istc.platinum.ws.app.service.planning.PlannerConfigurationService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;


/**
 * 
 */
@RestController
@RequestMapping("/api")
public class PlatinumWsAppRestController {

    private static final Logger logger = LoggerFactory.getLogger(PlatinumWsAppRestController.class);

    @Autowired
	private PlannerConfigurationService service;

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
    
    /**
     * 
     * @return
     */
    @GetMapping("/list/domains")
    public ResponseEntity<List<String>> listDomainFiles() {
        // get domain folder
        File folder = new File(this.service.getDomainFolder());
        String[] files = folder.list();
        if (files == null) return ResponseEntity.ok(Collections.emptyList());
        return ResponseEntity.ok(Arrays.asList(files));
    }

    /**
     * 
     * @return
     */
    @GetMapping("/list/problems")
    public ResponseEntity<List<String>> listProblemFiles() {
        // get domain folder
        File folder = new File(this.service.getProblemFolder());
        String[] files = folder.list();
        if (files == null) return ResponseEntity.ok(Collections.emptyList());
        return ResponseEntity.ok(Arrays.asList(files));
    }

    /**
     * TODO 
     * 
     * @param model
     * @return
     */
    @PostMapping("/write/ddl")
    public ResponseEntity<String> writeModel(@RequestBody String model) {

        // write the received model description
        logger.debug(model);
        // Save or process the model
        return ResponseEntity.ok("Model received");
    }

    /**
     * TODO 
     * 
     * @param problem
     * @return
     */
    @PostMapping("/write/pdl")
    public ResponseEntity<String> writeProblem(@RequestBody String problem) {

        // print received problem description
        logger.debug(problem);
        // Save or process the problem
        return ResponseEntity.ok("Problem received");
    }

}
