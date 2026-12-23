package it.cnr.istc.platinum.ws.app.controller;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;


import org.slf4j.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.HttpMediaTypeNotSupportedException;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import it.cnr.istc.platinum.ws.app.service.ex.PlannerConfigurationException;
import it.cnr.istc.platinum.ws.app.service.ex.PlanMarchalingException;
import it.cnr.istc.platinum.ws.app.service.middleware.mqtt.JsonMappingService;
import it.cnr.istc.platinum.ws.app.service.planning.ActingService;
import it.cnr.istc.platinum.ws.app.service.planning.PlanningService;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.lang.ex.NoSolutionFoundException;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.lang.ex.SynchronizationCycleException;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.lang.plan.SolutionPlan;
import it.cnr.istc.pst.platinum.control.acting.ActingAgentStatus;
import it.cnr.istc.pst.platinum.control.lang.ex.PlatformException;

import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;


/**
 *
 */
@RestController
@RequestMapping(value = "/api", produces = "application/json")
public class PlatinumWsAppRestController {

    private static final Logger logger = LoggerFactory.getLogger(PlatinumWsAppRestController.class);

    @Autowired
	private JsonMappingService mapper;

    @Autowired
	private PlanningService planning;

	@Autowired
	private ActingService acting;



    @Autowired
    private it.cnr.istc.platinum.ws.app.service.middleware.mqtt.MqttBrokerService mqttBroker;

    @GetMapping("/plan/status")
    public org.bson.Document plannerStatus() {
        return mqttBroker.diagnostics().append("planning", planning.isPlanning());
    }

    /**
     * This method is used to retrieve the last planned plan from the planning service.
     *
     * @return
     * @throws IOException
     */
    @GetMapping(value= "/plan/last", produces = "application/json")
    public ResponseEntity<?> getLastPlan() throws IOException {

        // check last planned plan
        if (this.planning.getSolutionPlan() != null) {
            // map plan to JSON
            SolutionPlan plan = this.planning.getSolutionPlan();
            // conver to JSON object
            ObjectNode jnode = this.mapper.plan2json(plan);
            // set last plan description
            return ResponseEntity.ok(jnode);
        } else {

            // empty response
            return ResponseEntity.noContent().build();
        }
    }

    /**
     * This method is used to retrieve the list of domain description files stored in the acting agent's working folder.
     *
     * @return
     */
    @GetMapping("/plan/domain/list")
    public ResponseEntity<List<String>> listDomainFiles() {
        // get domain folder
        File folder = new File(this.planning.getDomainFolder());
        String[] files = folder.list();
        if (files == null) return ResponseEntity.ok(Collections.emptyList());
        return ResponseEntity.ok(Arrays.asList(files));
    }

    /**
     * This method is used to retrieve the list of problem description files stored in the acting agent's working folder.
     *
     * @return
     */
    @GetMapping("/plan/problem/list")
    public ResponseEntity<List<String>> listProblemFiles() {
        // get domain folder
        File folder = new File(this.planning.getProblemFolder());
        String[] files = folder.list();
        if (files == null) return ResponseEntity.ok(Collections.emptyList());
        return ResponseEntity.ok(Arrays.asList(files));
    }

    /**
     * This method is used to receive a domain description (DDL) from the web interface and store it in the acting agent's working folder.
     *
     * @param model
     * @return
     */
    @PostMapping(value = "/plan/domain/write", consumes = "application/json")
    public ResponseEntity<ObjectNode> writeModel(@RequestBody JsonNode model) {
        return writePlanningInput(model, "model", "domain.ddl", true);
    }

    /**
     * This method is used to receive a problem description (PDL) from the web interface and store it in the acting agent's working folder.
     *
     * @param problem
     * @return
     */
    @PostMapping(value = "/plan/problem/write", consumes = "application/json")
    public ResponseEntity<ObjectNode> writeProblem(@RequestBody JsonNode problem) {
        return writePlanningInput(problem, "problem", "problem.pdl", false);
    }

    /**
     * Save and select a JSON planning input in the planner working folder.
     */
    private ResponseEntity<ObjectNode> writePlanningInput(JsonNode request, String field,
            String filename, boolean domain) {
        if (request == null || !request.isObject() || !request.path(field).isTextual()
                || request.path(field).asText().isBlank()) {
            return jsonResponse(HttpStatus.BAD_REQUEST, "error",
                    "Expected a JSON object with a non-empty string field '" + field + "'");
        }
        try {
            Path folder = Paths.get(this.planning.getPlannerWorkingFolder()).toAbsolutePath();
            Files.createDirectories(folder);
            Path file = folder.resolve(filename);
            Files.writeString(file, request.path(field).asText());
            if (domain) {
                this.planning.setDomainDescriptionFile(file.toString());
            } else {
                this.planning.setProblemDescriptionFile(file.toString());
            }
            return jsonResponse(HttpStatus.OK, "ok", field + " saved and selected");
        } catch (IOException ex) {
            logger.error("Unable to save planning input", ex);
            return jsonResponse(HttpStatus.INTERNAL_SERVER_ERROR, "error", "Unable to save planning input");
        }
    }

    /**
     * Upload and select a DDL file for subsequent planning.
     */
    @PostMapping(value = "/plan/domain/upload", consumes = "multipart/form-data")
    public ResponseEntity<ObjectNode> uploadDDL(@RequestParam("fileDdl") MultipartFile file) {
        return uploadPlanningInput(file, "domain.ddl", true);
    }

    /**
     * Upload and select a PDL file for subsequent planning.
     */
    @PostMapping(value = "/plan/problem/upload", consumes = "multipart/form-data")
    public ResponseEntity<ObjectNode> uploadPDL(@RequestParam("filePdl") MultipartFile file) {
        return uploadPlanningInput(file, "problem.pdl", false);
    }

    private ResponseEntity<ObjectNode> uploadPlanningInput(MultipartFile file, String filename,
            boolean domain) {
        String description = domain ? "Domain" : "Problem";
        if (file == null || file.isEmpty()) {
            return jsonResponse(HttpStatus.BAD_REQUEST, "error", description + " file must not be empty");
        }

        try {
            Path folder = Paths.get(this.planning.getPlannerWorkingFolder()).toAbsolutePath();
            Files.createDirectories(folder);
            Path destination = folder.resolve(filename);
            file.transferTo(destination.toFile());

            // Select the input only after the upload has been saved successfully.
            if (domain) {
                this.planning.setDomainDescriptionFile(destination.toString());
            } else {
                this.planning.setProblemDescriptionFile(destination.toString());
            }

            ObjectNode response = this.mapper.createObjectNode();
            response.put("status", "ok");
            response.put("message", description + " uploaded and selected");
            response.put("filename", filename);
            response.put("plannerReady", this.planning.isReady());
            return ResponseEntity.ok(response);
        } catch (IOException | IllegalStateException ex) {
            logger.error("Unable to upload planning input {}", filename, ex);
            return jsonResponse(HttpStatus.INTERNAL_SERVER_ERROR, "error",
                    "Unable to save " + description.toLowerCase() + " file");
        }
    }

    /**
     * Synthesize a plan using the currently selected domain and problem files.
     *
     * @return the synthesized plan, or a JSON error response
     */
    @PostMapping(value = "/plan/synthesis", produces = "application/json")
    public ResponseEntity<ObjectNode> synthesizePlan() {
        if (!this.planning.isReady()) {
            return jsonResponse(HttpStatus.CONFLICT, "error", "No planning scenario is configured");
        }
        try {
            SolutionPlan plan = this.planning.synthesis();
            if (plan == null) {
                return jsonResponse(HttpStatus.CONFLICT, "error", "No planning scenario is configured");
            }

            ObjectNode response = this.mapper.createObjectNode();
            response.put("status", "ok");
            response.set("plan", this.mapper.plan2json(plan));
            return ResponseEntity.ok(response);
        } catch (NoSolutionFoundException | PlannerConfigurationException ex) {
            logger.error("Unable to synthesize plan", ex);
            return jsonResponse(HttpStatus.UNPROCESSABLE_ENTITY, "error", ex.getMessage());
        } catch (PlanMarchalingException | IOException ex) {
            logger.error("Unable to serialize plan", ex);
            return jsonResponse(HttpStatus.INTERNAL_SERVER_ERROR, "error", "Unable to serialize plan");
        }
    }

    /**
     * Return the current acting agent state, including OFFLINE when no agent is configured.
     */
    @GetMapping("/act/status")
    public ResponseEntity<ObjectNode> getActingStatus() {
        return statusResponse("Current acting agent status");
    }

    /**
     * This method is used to receive a platform mapping model (XML) from the web interface and store it in the acting agent's working folder.
     *
     * @param file
     * @return
     */
    @PostMapping("/act/model/upload")
    public ResponseEntity<ObjectNode> uploadActingModel(@RequestParam("fileDdl") MultipartFile file) {

        if (file == null || file.isEmpty()) {
            return jsonResponse(HttpStatus.BAD_REQUEST, "error", "The acting model file is empty");
        }

		try {

            // Create the folder if it doesn't exist
            Path uploadPath = Paths.get(this.acting.getAgentWorkingFolder());
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            // Save the domain file
            Path filePath = uploadPath.resolve("model.ddl");
            file.transferTo(filePath.toFile());
            this.planning.setDomainDescriptionFile(filePath.toString());
            logger.info("Upload acting model (DDL) into acting home folder  [" + this.acting.getAgentWorkingFolder() + "]");

        } catch (IOException e) {
			// error writing file
            logger.error("Unable to upload acting model", e);
            return jsonResponse(HttpStatus.INTERNAL_SERVER_ERROR, "error", e.getMessage());
        }

        return statusResponse("Domain uploaded and selected; Setup is required to load it into the agent");
    }

    /**
     * This method is used to receive a platform mapping model (XML) from the web interface and store it in the acting agent's working folder.
     *
     * @param file
     * @return
     */
    @PostMapping("/act/deployment/upload")
    public ResponseEntity<ObjectNode> uploadPlatformMapping(@RequestParam("mappingFile") MultipartFile file) {

        if (file == null || file.isEmpty()) {
            return jsonResponse(HttpStatus.BAD_REQUEST, "error", "The platform mapping file is empty");
        }

		try {

            // Create the folder if it doesn't exist
            Path uploadPath = Paths.get(this.acting.getAgentWorkingFolder());
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            // Save the domain file
            Path filePath = this.acting.getUploadedPlatformMappingPath();
            file.transferTo(filePath.toFile());
            logger.info("Upload platform mapping model (XML) into acting home folder  [" + this.acting.getAgentWorkingFolder() + "]");

        } catch (IOException e) {
			// error writing file
            logger.error("Unable to upload platform mapping", e);
            return jsonResponse(HttpStatus.INTERNAL_SERVER_ERROR, "error", e.getMessage());
        }

        return statusResponse("Platform mapping uploaded");
    }

    /**
     * This method configures and starts the acting agent. It loads configuration parameters (e.g. the acting model) from the INPUT configuration file and starts the acting agent.
     *
     * @return
     * @throws PlatformException
     */
    @PostMapping("/act/prepare")
    public ResponseEntity<ObjectNode> setupActingAgent() {

		try {

			// setup the acting agent
			this.acting.setup();
			logger.info("Acting agent setup seuccessfully [" + this.acting.getStatus() + "]");

        } catch (PlannerConfigurationException | PlatformException ex) {
            logger.error("Unable to setup the acting agent", ex);
            return jsonResponse(HttpStatus.INTERNAL_SERVER_ERROR, "error", ex.getMessage());
		}


        try {

			// setup the acting agent
			this.acting.start();
			logger.info("Acting agent started [" + this.acting.getStatus() + "]");

        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            logger.error("Unable to start the acting agent", ex);
            return jsonResponse(HttpStatus.INTERNAL_SERVER_ERROR, "error", ex.getMessage());
        } catch (PlannerConfigurationException | PlatformException | SynchronizationCycleException ex) {
            logger.error("Unable to start the acting agent", ex);
            return jsonResponse(HttpStatus.INTERNAL_SERVER_ERROR, "error", ex.getMessage());
		}

        return statusResponse("Acting agent started");
	}

    /**
     * This method stops the acting agent and releases all resources. The acting agent is stopped and its status is set to OFFLINE.
     *
     * @return
     * @throws PlatformException
     */
    @PostMapping("/act/stop")
    public ResponseEntity<ObjectNode> stopActingAgent() {

		try {

			// setup the acting agent
			this.acting.stop();
			logger.info("Acting agent stopped [" + this.acting.getStatus() + "]");

        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            logger.error("Unable to stop the acting agent", ex);
            return jsonResponse(HttpStatus.INTERNAL_SERVER_ERROR, "error", ex.getMessage());
        } catch (PlannerConfigurationException | PlatformException ex) {
            logger.error("Unable to stop the acting agent", ex);
            return jsonResponse(HttpStatus.INTERNAL_SERVER_ERROR, "error", ex.getMessage());
		}

        return statusResponse("Acting agent stopped");
	}

    /**
     * This method is used to buffer a new goal for the acting agent. The goal is received as a JSON object in the request body and is buffered for execution by the acting agent.
     *
     * @param goalData
     * @return
     */
    @PostMapping(value = "/act/goal", consumes = "application/json")
    public ResponseEntity<ObjectNode> bufferAgentGoal(@RequestBody JsonNode goalData) {
        String error = validateGoal(goalData);
        if (error != null) {
            return jsonResponse(HttpStatus.BAD_REQUEST, "error", error);
        }
        ActingAgentStatus status = this.acting.getStatus();
        if (status != ActingAgentStatus.READY && status != ActingAgentStatus.RUNNING) {
            return jsonResponse(HttpStatus.CONFLICT, "error", "The acting agent is not ready");
        }
        try {
            this.acting.buffer(goalData);
        } catch (RuntimeException ex) {
            logger.error("Unable to buffer agent goal", ex);
            return jsonResponse(HttpStatus.INTERNAL_SERVER_ERROR, "error", "Unable to buffer agent goal");
        }
        return statusResponse("Goal buffered");
    }

    private String validateGoal(JsonNode request) {
        if (request == null || !request.isObject() || !request.path("goals").isArray()
                || request.path("goals").isEmpty()) {
            return "Expected a JSON object with a non-empty 'goals' array";
        }
        for (String field : new String[] {"goals", "facts"}) {
            JsonNode tokens = request.get(field);
            if (tokens == null) {
                continue;
            }
            if (!tokens.isArray()) {
                return "'" + field + "' must be an array";
            }
            for (JsonNode token : tokens) {
                if (!token.isObject() || !token.path("component").isTextual()
                        || token.path("component").asText().isBlank()
                        || !token.path("predicate").isTextual()
                        || token.path("predicate").asText().isBlank()) {
                    return "Each token requires non-empty 'component' and 'predicate' strings";
                }
                JsonNode parameters = token.get("parameters");
                if (parameters != null && !parameters.isNull()) {
                    if (!parameters.isArray()) {
                        return "'parameters' must be an array of strings";
                    }
                    for (JsonNode parameter : parameters) {
                        if (!parameter.isTextual()) {
                            return "'parameters' must be an array of strings";
                        }
                    }
                }
                for (String fieldName : new String[] {"start", "end", "duration"}) {
                    JsonNode bounds = token.get(fieldName);
                    if (bounds != null && !bounds.isNull()
                            && (!bounds.isArray() || bounds.size() != 2
                                || !bounds.get(0).isIntegralNumber() || !bounds.get(0).canConvertToLong()
                                || !bounds.get(1).isIntegralNumber() || !bounds.get(1).canConvertToLong()
                                || bounds.get(0).asLong() > bounds.get(1).asLong())) {
                        return "'" + fieldName + "' must contain two ordered 64-bit integer bounds";
                    }
                }
            }
        }
        return null;
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ObjectNode> missingUploadPart(MissingServletRequestPartException ex) {
        return jsonResponse(HttpStatus.BAD_REQUEST, "error",
                "Required file part '" + ex.getRequestPartName() + "' is missing");
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ObjectNode> unsupportedContentType(HttpMediaTypeNotSupportedException ex) {
        return jsonResponse(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "error",
                "Unsupported Content-Type; expected " + ex.getSupportedMediaTypes());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ObjectNode> invalidJson(HttpMessageNotReadableException ex) {
        return jsonResponse(HttpStatus.BAD_REQUEST, "error", "A valid JSON request body is required");
    }

    private ResponseEntity<ObjectNode> statusResponse(String message) {
        ObjectNode response = this.mapper.createObjectNode();
        response.put("status", this.acting.getStatus().name());
        response.put("message", message);
        return ResponseEntity.ok(response);
    }

    private ResponseEntity<ObjectNode> jsonResponse(HttpStatus status, String responseStatus, String message) {
        ObjectNode response = this.mapper.createObjectNode();
        response.put("status", responseStatus);
        response.put("message", message == null ? "" : message);
        return ResponseEntity.status(status).body(response);
    }

}
