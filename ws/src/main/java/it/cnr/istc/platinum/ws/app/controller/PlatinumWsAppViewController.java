package it.cnr.istc.platinum.ws.app.controller;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.slf4j.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import it.cnr.istc.platinum.ws.app.service.ex.PlannerConfigurationException;
import it.cnr.istc.platinum.ws.app.service.ex.PlanMarchalingException;
import it.cnr.istc.platinum.ws.app.service.middleware.mqtt.JsonMappingService;
import it.cnr.istc.platinum.ws.app.service.planning.PlanningService;
import it.cnr.istc.platinum.ws.app.service.planning.ActingService;
import it.cnr.istc.platinum.ws.app.service.planning.PlanningModelLibrary;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.lang.ex.NoSolutionFoundException;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.lang.ex.SynchronizationCycleException;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.lang.plan.SolutionPlan;
import it.cnr.istc.pst.platinum.control.acting.ActingAgentStatus;
import it.cnr.istc.pst.platinum.control.lang.ex.PlatformException;

/**
 * View Controller - MVC Pattern
 */
@Controller
public class PlatinumWsAppViewController implements ErrorController {

	private static final Logger logger = LoggerFactory.getLogger(PlatinumWsAppViewController.class);

	@Autowired
	private JsonMappingService mapper;

	@Autowired
	private PlanningService planning;

	@Autowired
	private ActingService acting;

	/**
	 * 
	 * @return
	 */
	@GetMapping("/")
	public String home(Model model) {
		model.addAttribute("page", "home");
        return "home";
	}

	/**
	 * 
	 * @return
	 */
	@GetMapping("/configure")
	public String configure(Model model) {

		// get predefined planning scenarios
		List<PlanningModelLibrary> scenarios = Arrays.asList(PlanningModelLibrary.values());
		model.addAttribute("scenarios", scenarios);
		model.addAttribute("page", "configure");
		return "configure";
	}

	/**
	 * 
	 * @param entity
	 * @return
	 */
	@PostMapping("/configure/select")
	public String selectScenario(@RequestParam("scenarioSelect") String scenarioId, RedirectAttributes redirectAttributes) {

		// get the planning scenario 
		PlanningModelLibrary scenario = PlanningModelLibrary.find(scenarioId);
		// check scenario
		if (scenario != null) { 

            Path ddlPath = Paths.get(this.planning.getDomainFolder()).resolve(scenario.getDdl());
            Path pdlPath = Paths.get(this.planning.getProblemFolder()).resolve(scenario.getPdl());
            for (Path input : List.of(ddlPath, pdlPath)) {
                if (!java.nio.file.Files.isRegularFile(input) || !java.nio.file.Files.isReadable(input)) {
                    redirectAttributes.addFlashAttribute("mError", "Scenario file is missing or unreadable: " + input
                        + ". Check application.home and the mounted resources directory.");
                    return "redirect:/configure";
                }
            }
            this.planning.setDomainDescriptionFile(ddlPath.toString());
            this.planning.setProblemDescriptionFile(pdlPath.toString());

			redirectAttributes.addFlashAttribute("message", "Planning scenario \"" + scenario.getLabel() + "\" configured successfully.");
			redirectAttributes.addFlashAttribute("mReady", "Model ready for planning! Go to the \"Planning\" tab");
			return "redirect:/configure";

		} else {

			redirectAttributes.addFlashAttribute("mError", "No planning scenario configured, please select a valid scenario.");
			return "redirect:/configure";
		}
	
	}
	

	/**
	 * 
	 * @return
	 */
	@GetMapping("/plan")
	public String plan(Model model) {
		
		try {

			// initialize JSON plan description
			String jplan = this.mapper.createObjectNode().toPrettyString();
			// check if the planner has been configured
			SolutionPlan plan = this.planning.getSolutionPlan();
			if (plan != null) {

				// convert solution plan	
				ObjectNode jnode = this.mapper.plan2json(plan);
				// format plan object as JSON string
				jplan = jnode.toPrettyString();
				// add last update time properly formatted
				SimpleDateFormat formatter = new SimpleDateFormat("HH:mm (dd-MM-YYYY)");
				model.addAttribute("updateTime", formatter.format(this.planning.getTime()));
			}
			
			// add attribute
			model.addAttribute("plannerOutput", jplan);

		} catch (IOException ex) {
			logger.warn("Unable to parse the solution plan as JSON object " + ex.getMessage());
			model.addAttribute("plannerOutput", "{}");
		}
		
		model.addAttribute("plannerReady", this.planning.isReady());
		model.addAttribute("page", "plan");
        return "plan";
	}

	/**
	 * 
	 * @param model
	 * @return
	 */
	@PostMapping("/plan/synthesis")
	public String synthesis(RedirectAttributes redirectAttributes, Model model) {

		try {

			// synthesize a valid plan
			SolutionPlan plan = this.planning.synthesis();
			// log plan found
			logger.debug("Plan found:\n" + plan);
			if (plan != null) {
				
				// format the plan as JSON string
				String jplan = this.mapper.plan2json(plan).toPrettyString();
				// add feedback message
				redirectAttributes.addFlashAttribute("mReady", "Plan found and published to broker");
				model.addAttribute("plannerOutput", jplan);
			}

		} catch (IOException ex) {
			logger.error("Error publishing plan through MQTT Broker: " + ex.getMessage());
			redirectAttributes.addAttribute("mError", "Unable to publish plan to the broker: " + ex.getMessage());
			model.addAttribute("plannerOutput", "{}");

		} catch (PlannerConfigurationException ex) {
			logger.error("Unable to setup planning process: " + ex.getMessage());
			redirectAttributes.addFlashAttribute("mError", "Unable to setup planning process: " + ex.getMessage());
			model.addAttribute("plannerOutput", "{}");

		} catch (NoSolutionFoundException ex) {

			logger.warn("Unable to find a valid plan " + ex.getMessage());
			redirectAttributes.addFlashAttribute("mWarn", "Unable to find a valid plan: " + ex.getMessage());
			model.addAttribute("plannerOutput", "{}");

		} catch (PlanMarchalingException ex) {
			logger.warn("Unable to convert plan to valid JSON: " + ex.getMessage());
			redirectAttributes.addFlashAttribute("mWarn", "Unable to convert plan to valid JSON");
			model.addAttribute("plannerOutput", "{}");
		}

		// set attribute
		model.addAttribute("plannerReady", this.planning.isReady());
		model.addAttribute("page", "plan");
        return "plan";
	}

    /**
	 * 
	 * @return
	 */
	@RequestMapping("/error")
	public String error() {
		// return general message
        return "error";
	}

	/**
	 * 
	 * @param file
	 * @param redirectAttributes
	 * @return
	 */
	@PostMapping("/planning/upload/ddl")
    public String uploadDDL(@RequestParam("fileDdl") MultipartFile file,
                                   RedirectAttributes redirectAttributes,
								   Model model) {


		// check input file
		if (file.isEmpty()) {

			redirectAttributes.addFlashAttribute("message", "Please select a file to upload.");
			model.addAttribute("page", "configure");
            return "redirect:/configure";
        }

		try {

            // Create the folder if it doesn't exist
            Path uploadPath = Paths.get(this.planning.getPlannerWorkingFolder());
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            // Save the domain file
            Path filePath = uploadPath.resolve("domain.ddl");
            file.transferTo(filePath.toFile());
			// set domain file 
			this.planning.setDomainDescriptionFile(filePath.toString());
			logger.info("Set DDL: " + this.planning.getDomainDescriptionFile());

            redirectAttributes.addFlashAttribute("message",
                    "Domain Description successfully uploaded '" + file.getName() + "' to " + filePath);

        } catch (IOException e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("message",
                    "Failed to upload file: " + e.getMessage());
        }

		
		// check if model ready
		if (this.planning.isReady()) {
			redirectAttributes.addFlashAttribute("mReady", "Model ready for planning! Go to the \"Planning\" tab");
		}

		// redirect
		model.addAttribute("page", "configure");
        return "redirect:/configure";
    }


	/**
	 * 
	 * @param file
	 * @param redirectAttributes
	 * @return
	 */
	@PostMapping("/planning/upload/pdl")
    public String uploadPDL(@RequestParam("filePdl") MultipartFile file,
                                   RedirectAttributes redirectAttributes,
								   Model model) {

		// check input file
		if (file.isEmpty()) {
			redirectAttributes.addFlashAttribute("message", "Please select a file to upload.");
			model.addAttribute("page", "configure");
            return "redirect:/configure";
        }

		try {

            // Create the folder if it doesn't exist
            Path uploadPath = Paths.get(this.planning.getPlannerWorkingFolder());
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            // Save the problem file
            Path filePath = uploadPath.resolve("problem.pdl");
            file.transferTo(filePath.toFile());
			// set domain file 
			this.planning.setProblemDescriptionFile(filePath.toString());
			logger.info("Set PDL: " + this.planning.getDomainDescriptionFile());

            redirectAttributes.addFlashAttribute("message",
                    "Propblem description successfully uploaded to " + filePath);

        } catch (IOException e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("message",
                    "Failed to upload file: " + e.getMessage());
        }


		// check if model ready
		if (this.planning.isReady()) {
			redirectAttributes.addFlashAttribute("mReady", "Model ready for planning! Go to the \"Planning\" tab");
		}

		// redirect 
		model.addAttribute("page", "configure");
        return "redirect:/configure";
    }

	/**
	 * 
	 * @param model
	 * @return
	 */
	@GetMapping("/write")
    public String showWritePage(Model model) {
        return "redirect:/configure#model-editor";
    }

	/**
	 * 
	 * @return
	 */
	@GetMapping("/acting")
	public String execute(RedirectAttributes redirectAttributes, Model model) {
		
		// get agent service status
		ActingAgentStatus status = this.acting.getStatus();
		// set the status label
		model.addAttribute("status", status.name());
		model.addAttribute("page", "acting");
        return "acting";
	}

	/**
	 * 
	 * @return
	 */
	@GetMapping("/mixed")
	public String mixed(Model model) {
		
		try {

			// initialize JSON plan description
			String jplan = this.mapper.createObjectNode().toPrettyString();
			// check if the planner has been configured
			SolutionPlan plan = this.planning.getSolutionPlan();
			if (plan != null) {

				// convert solution plan	
				ObjectNode jnode = this.mapper.plan2json(plan);
				// format plan object as JSON string
				jplan = jnode.toPrettyString();
				// add last update time properly formatted
				SimpleDateFormat formatter = new SimpleDateFormat("HH:mm (dd-MM-YYYY)");
				model.addAttribute("updateTime", formatter.format(this.planning.getTime()));
			}
			
			// add attribute
			model.addAttribute("plannerOutput", jplan);

		} catch (IOException ex) {
			logger.warn("Unable to parse the solution plan as JSON object " + ex.getMessage());
			model.addAttribute("plannerOutput", "{}");
		}
		
		model.addAttribute("plannerReady", this.planning.isReady());
		model.addAttribute("page", "mixed");
        return "mixed";
	}

	/**
	 * 
	 * @param redirectAttributes
	 * @param model
	 * @return
	 */
	@PostMapping("/mixed/revise")
	public String revise(RedirectAttributes redirectAttributes, Model model) {

		try {

			// synthesize a valid plan
			SolutionPlan plan = this.planning.synthesis();
			// log plan found
			logger.debug("Plan found:\n" + plan);
			if (plan != null) {
				
				// format the plan as JSON string
				String jplan = this.mapper.plan2json(plan).toPrettyString();
				// add feedback message
				redirectAttributes.addFlashAttribute("mReady", "Plan found and published to broker");
				model.addAttribute("plannerOutput", jplan);
			}

		} catch (IOException ex) {
			logger.error("Error publishing plan through MQTT Broker: " + ex.getMessage());
			redirectAttributes.addAttribute("mError", "Unable to publish plan to the broker: " + ex.getMessage());
			model.addAttribute("plannerOutput", "{}");

		} catch (PlannerConfigurationException ex) {
			logger.error("Unable to setup planning process: " + ex.getMessage());
			redirectAttributes.addFlashAttribute("mError", "Unable to setup planning process: " + ex.getMessage());
			model.addAttribute("plannerOutput", "{}");

		} catch (NoSolutionFoundException ex) {

			logger.warn("Unable to find a valid plan " + ex.getMessage());
			redirectAttributes.addFlashAttribute("mWarn", "Unable to find a valid plan: " + ex.getMessage());
			model.addAttribute("plannerOutput", "{}");

		} catch (PlanMarchalingException ex) {
			logger.warn("Unable to convert plan to valid JSON: " + ex.getMessage());
			redirectAttributes.addFlashAttribute("mWarn", "Unable to convert plan to valid JSON");
			model.addAttribute("plannerOutput", "{}");
		}

		// set attribute
		model.addAttribute("plannerReady", this.planning.isReady());
		model.addAttribute("page", "mixed");
        return "mixed";
	}


	/**
	 * 
	 * @param file
	 * @param redirectAttributes
	 * @param model
	 * @return
	 */
	@PostMapping("/acting/upload/model")
    public String uploadActingModel(@RequestParam("fileDdl") MultipartFile file,
                                   RedirectAttributes redirectAttributes,
								   Model model) {
		// check input file
		if (file.isEmpty()) {
			redirectAttributes.addFlashAttribute("message", "Please select an acting model (a DDL file) to upload.");
			model.addAttribute("page", "acting");
            return "redirect:/acting";
        }

		try {

            // Create the folder if it doesn't exist
            Path uploadPath = Paths.get(this.acting.getAgentWorkingFolder());
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            // Save the domain file
            Path filePath = uploadPath.resolve("model.ddl");
			// check file 
			if (filePath != null && filePath.toFile() != null) {

				// do file transfer
				file.transferTo(filePath.toFile());
                this.planning.setDomainDescriptionFile(filePath.toString());
				logger.info("Upload acting model (DDL) into acting home folder  [" + this.acting.getAgentWorkingFolder() + "]");
				redirectAttributes.addFlashAttribute("message",
						"Domain Description successfully uploaded '" + file.getName() + "' to " + filePath);
			} else {

				// warning
				redirectAttributes.addFlashAttribute("mWarn",
						"Unreliable backend path for transferring file '" + file.getName() + "' to " + filePath);
			}

        } catch (IOException e) {
			// error writing file
            logger.error(e.getMessage());
			// set message
            redirectAttributes.addFlashAttribute("message",
                    "Failed to upload file: " + e.getMessage());
        }

		// get agent service status
		ActingAgentStatus status = this.acting.getStatus();
		// set attributes
		model.addAttribute("status", status.name());
		model.addAttribute("page", "acting");
        return "redirect:/acting";
    }


	/**
	 * 
	 * @param file
	 * @param redirectAttributes
	 * @param model
	 * @return
	 */
	@PostMapping("/acting/upload/mapping")
    public String uploadPlatformMapping(@RequestParam("mappingFile") MultipartFile file,
                                   RedirectAttributes redirectAttributes,
								   Model model) {
		// check input file
		if (file.isEmpty()) {
			redirectAttributes.addFlashAttribute("message", "Please select a platform mapping file (a XML file) to upload.");
			model.addAttribute("page", "acting");
            return "redirect:/acting";
        }

		try {

            // Create the folder if it doesn't exist
            Path uploadPath = Paths.get(this.acting.getAgentWorkingFolder());
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            // Save the domain file
            Path filePath = this.acting.getUploadedPlatformMappingPath();
			// check file
			if (filePath != null && filePath.toFile() != null) {

				file.transferTo(filePath.toFile());
				logger.info("Upload platform mapping model (XML) into acting home folder  [" + this.acting.getAgentWorkingFolder() + "]");
				redirectAttributes.addFlashAttribute("message",
						"Domain Description successfully uploaded '" + file.getName() + "' to " + filePath);
			} else {
				
				// warning
				redirectAttributes.addFlashAttribute("mWarn",
						"Unreliable backend path for transferring file '" + file.getName() + "' to " + filePath);
			}

        } catch (IOException e) {
			// error writing file
            logger.error(e.getMessage());
			// set message
            redirectAttributes.addFlashAttribute("message",
                    "Failed to upload file: " + e.getMessage());
        }

		// get agent service status
		ActingAgentStatus status = this.acting.getStatus();
		// set attributes
		model.addAttribute("status", status.name());
		model.addAttribute("page", "acting");
        return "redirect:/acting";
    }


	/**
	 * Setup the acting agent 
	 * 
	 * 
	 * @param redirectAttributes
	 * @param model
	 * @return
	 * @throws PlatformException 
	 */
	@PostMapping("/acting/setup")
	public String setupActingAgent(RedirectAttributes redirectAttributes, Model model) throws PlatformException {

		try {

			// setup the acting agent
			this.acting.setup();
			logger.info("Acting agent setup seuccessfully [" + this.acting.getStatus() + "]");
			redirectAttributes.addFlashAttribute("mReady", "Acting agent setup successfully");

		} catch (PlannerConfigurationException ex) {
			logger.error("Unable to setup the acting agent: " + ex.getMessage());
			redirectAttributes.addFlashAttribute("mWarn", "Unable to setup the acting agent: " + ex.getMessage());
		}

		// get agent service status
		ActingAgentStatus status = this.acting.getStatus();
		// set attribute
		model.addAttribute("status", status.name());
		model.addAttribute("page", "acting");
     	return "redirect:/acting";
	}


	/**
	 * Start the acting agent 
	 * 
	 * 
	 * @param redirectAttributes
	 * @param model
	 * @return
	 * @throws SynchronizationCycleException 
	 * @throws PlatformException 
	 */
	@PostMapping("/acting/start")
	public String startActingAgent(RedirectAttributes redirectAttributes, Model model) throws PlatformException, SynchronizationCycleException {

		try {

			// setup the acting agent
			this.acting.start();
			logger.info("Acting agent started [" + this.acting.getStatus() + "]");
			redirectAttributes.addFlashAttribute("mReady", "Acting agent started");

		} catch (InterruptedException | PlannerConfigurationException ex) {
			logger.error("Unable to start the acting agemt: " + ex.getMessage());
			redirectAttributes.addFlashAttribute("mWarn", "Unable to start the acting agent: " + ex.getMessage());
		}

		// get agent service status
		ActingAgentStatus status = this.acting.getStatus();
		// set attribute
		model.addAttribute("status", status.name());
		model.addAttribute("page", "acting");
     	return "redirect:/acting";
	}


	/**
	 * Stop the acting agent 
	 * 
	 * 
	 * @param redirectAttributes
	 * @param model
	 * @return
	 * @throws PlatformException 
	 */
	@PostMapping("/acting/stop")
	public String stopActingAgent(RedirectAttributes redirectAttributes, Model model) throws PlatformException {

		try {

			// setup the acting agent
			this.acting.stop();
			logger.info("Acting agent stopped [" + this.acting.getStatus() + "]");
			redirectAttributes.addFlashAttribute("mReady", "Acting agent stopped");

		} catch (InterruptedException | PlannerConfigurationException ex) {
			logger.error("Unable to stop the acting agemt: " + ex.getMessage());
			redirectAttributes.addFlashAttribute("mWarn", "Unable to stop the acting agent: " + ex.getMessage());
		}

		// get agent service status
		ActingAgentStatus status = this.acting.getStatus();
		// set attribute
		model.addAttribute("status", status.name());
		model.addAttribute("page", "acting");
     	return "redirect:/acting";
	}

	/**
	 * 
	 * @param redirectAttributes
	 * @param model
	 * @return
	 */
	@PostMapping("/acting/goal")
	public String bufferAgentGoal(@RequestBody Map<String, Object> goalData, RedirectAttributes redirectAttributes, Model model) {

		// get JSON structure from data
		JsonNode jnode = this.mapper.parse(goalData);
		logger.info("Received goal: " + jnode.toPrettyString());
		// bufer agent task
		this.acting.buffer(jnode);


		// get agent service status
		ActingAgentStatus status = this.acting.getStatus();
		// set attribute
		model.addAttribute("status", status.name());
		model.addAttribute("page", "acting");
     	return "redirect:/acting";
	}
}
