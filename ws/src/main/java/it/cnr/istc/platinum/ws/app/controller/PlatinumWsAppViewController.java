package it.cnr.istc.platinum.ws.app.controller;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.List;

import org.eclipse.paho.client.mqttv3.MqttException;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import it.cnr.istc.platinum.ws.app.service.ex.PlannerConfigurationError;
import it.cnr.istc.platinum.ws.app.service.ex.PlanMarchalingException;
import it.cnr.istc.platinum.ws.app.service.middleware.mqtt.JsonMappingService;
import it.cnr.istc.platinum.ws.app.service.middleware.mqtt.MqttBrokerService;
import it.cnr.istc.platinum.ws.app.service.planning.PlanningService;
import it.cnr.istc.platinum.ws.app.service.planning.ActingService;
import it.cnr.istc.platinum.ws.app.service.planning.PlanningModelLibrary;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.lang.ex.NoSolutionFoundException;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.lang.plan.SolutionPlan;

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

	@Autowired
	private MqttBrokerService broker;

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

			// set domain description
			Path domPath = Paths.get(this.planning.getDomainFolder());
			Path ddlPath = domPath.resolve(scenario.getDdl());
			// configure planning serice
			this.planning.setDomainDescriptionFile(ddlPath.toString());
			logger.info("Set DDL: " + this.planning.getDomainDescriptionFile());


			// set problem description
			Path proPath = Paths.get(this.planning.getProblemFolder());
			Path pdlPath = proPath.resolve(scenario.getPdl());
			// configure planning serice
			this.planning.setProblemDescriptionFile(pdlPath.toString());
			logger.info("Set PDL: " + this.planning.getProblemDescriptionFile());

			redirectAttributes.addFlashAttribute("message", "Planning scenario \"" + scenario.getLabel() + "\" configured successfully.");
			redirectAttributes.addFlashAttribute("mReady", "Model ready for planning! Go to the \"Plan\" tab");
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

				// publish the plan through the broker
				logger.debug("Publishing plan to topic \"" + this.broker.getTopicSynthesis() + "\"");
				this.broker.publish(
					this.broker.getTopicSynthesis(), 
					plan);
				
				// format the plan as JSON string
				String jplan = this.mapper.plan2json(plan).toPrettyString();
				// add feedback message
				redirectAttributes.addFlashAttribute("mReady", "Plan found and published to broker");
				model.addAttribute("plannerOutput", jplan);
			}

		} catch (IOException | MqttException ex) {
			logger.error("Error publishing plan through MQTT Broker: " + ex.getMessage());
			redirectAttributes.addAttribute("mError", "Unable to publish plan to the broker: " + ex.getMessage());
			model.addAttribute("plannerOutput", "{}");

		} catch (PlannerConfigurationError ex) {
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
	@GetMapping("/execute")
	public String execute(RedirectAttributes redirectAttributes, Model model) {
		
		try {
			// start agent
			this.acting.start();
		} catch(Exception ex) {
			logger.warn(ex.getMessage());
		}

		/**
		 * TODO - Replace with ACTING
		 */

		model.addAttribute("page", "execute");
        return "execute";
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
	@PostMapping("/upload/ddl")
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
            Path uploadPath = Paths.get(this.planning.getPlannerHomeFolder());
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
			redirectAttributes.addFlashAttribute("mReady", "Model ready for planning! Go to the \"Plan\" tab");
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
	@PostMapping("/upload/pdl")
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
            Path uploadPath = Paths.get(this.planning.getPlannerHomeFolder());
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
			redirectAttributes.addFlashAttribute("mReady", "Model ready for planning! Go to the \"Plan\" tab");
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
		model.addAttribute("page", "write");
        return "write";
    }
}
