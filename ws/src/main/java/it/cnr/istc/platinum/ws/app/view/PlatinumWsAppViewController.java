package it.cnr.istc.platinum.ws.app.view;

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

import it.cnr.istc.platinum.ws.app.service.middleware.mqtt.MqttBrokerService;
import it.cnr.istc.platinum.ws.app.service.planning.PlannerConfigurationService;
import it.cnr.istc.platinum.ws.app.service.planning.PredefinedPlanningScenarios;
import it.cnr.istc.platinum.ws.triffid.DefaultPlanner;
import it.cnr.istc.pst.platinum.ai.deliberative.Planner;
import it.cnr.istc.pst.platinum.ai.deliberative.PlannerBuilder;
import it.cnr.istc.pst.platinum.ai.framework.domain.PlanDataBaseBuilder;
import it.cnr.istc.pst.platinum.ai.framework.domain.component.PlanDataBase;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.lang.ex.NoSolutionFoundException;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.lang.ex.ProblemInitializationException;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.lang.ex.SynchronizationCycleException;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.lang.plan.SolutionPlan;
import org.springframework.web.bind.annotation.RequestBody;



/**
 * View Controller - MVC Pattern
 */
@Controller
public class PlatinumWsAppViewController implements ErrorController {

	private static final Logger logger = LoggerFactory.getLogger(PlatinumWsAppViewController.class);

	@Autowired
	private PlannerConfigurationService service;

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
		List<PredefinedPlanningScenarios> scenarios = Arrays.asList(PredefinedPlanningScenarios.values());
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
		PredefinedPlanningScenarios scenario = PredefinedPlanningScenarios.find(scenarioId);
		// check scenario
		if (scenario != null) { 

			// set domain description
			Path domPath = Paths.get(this.service.getDomainFolder());
			Path ddlPath = domPath.resolve(scenario.getDdl());
			// configure planning serice
			this.service.setDomainDescriptionFile(ddlPath.toString());
			logger.info("Set DDL: " + this.service.getDomainDescriptionFile());


			// set problem description
			Path proPath = Paths.get(this.service.getProblemFolder());
			Path pdlPath = proPath.resolve(scenario.getPdl());
			// configure planning serice
			this.service.setProblemDescriptionFile(pdlPath.toString());
			logger.info("Set PDL: " + this.service.getProblemDescriptionFile());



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

		// check if the planner has been configured
		boolean ready = this.service.isReady();

		// check any pending plan
		if (this.service.getSolutionPlan() != null) {
			
			try {

				// map plan object to JSON
				JsonNode jnode = this.service.plan2json();
				String jplan = jnode.toPrettyString();

				// log plan found
				logger.info("Plan found:\n" + jplan);
				// add attribute
				model.addAttribute("plannerOutput", jplan);
				// add last update time properly formatted
				SimpleDateFormat formatter = new SimpleDateFormat("HH:mm (dd-MM-YYYY)");
				model.addAttribute("updateTime", formatter.format(this.service.getTime()));
			} catch (IOException ex) {
				logger.warn("Unable to parse the solution plan as JSON object " + ex.getMessage());
				model.addAttribute("plannerOutput", "{}");
			}
			
		} else {
			model.addAttribute("plannerOutput", "{}");
		}

		model.addAttribute("plannerReady", ready);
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

		// get planning files
		String ddl = this.service.getDomainDescriptionFile();
		String pdl = this.service.getProblemDescriptionFile();

		try {

			logger.info("Create a plan database structure from the given DDL and PDL files.");
			PlanDataBase pdb = PlanDataBaseBuilder.createAndSet(ddl, pdl);

			logger.info("Create a default planning instance.");
			Planner planner = PlannerBuilder.createAndSet(DefaultPlanner.class, pdb);

			logger.info("Start the planning process");
			SolutionPlan plan = planner.plan();
			// update the service with the plan 
			this.service.setPlan(plan);


			// map plan object to JSON
			JsonNode jnode = this.service.plan2json();
			String jplan = jnode.toPrettyString();
			logger.debug("Solution plan: \n" + jplan);
			
			// connect to the broker
			this.broker.connect();
			// publish the plan through the broker
			this.broker.publish(this.broker.getTopicSynthesis(), jplan);

		} catch (SynchronizationCycleException | ProblemInitializationException ex) {
			logger.error("Unable to create a plan database structure: " + ex.getMessage());
			model.addAttribute("plannerOutput", "{}");
		} catch (NoSolutionFoundException ex) {
			logger.warn("Unable to find a valid plan " + ex.getMessage());
			model.addAttribute("plannerOutput", "{}");
		} catch (IOException ex) {
			logger.error("Error converting plan to JSON format: " + ex.getMessage());
		} catch (MqttException ex) {
			logger.warn("Error publishing plan through MQTT Broker: " + ex.getMessage());
		} finally {
			// close connection with the broker
			this.broker.disconnect();
		}

		model.addAttribute("page", "plan");
        return "redirect:/plan";
	}

	/**
	 * 
	 * @return
	 */
	@GetMapping("/execute")
	public String execute(Model model) {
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
    public String uploadDDL(@RequestParam("file") MultipartFile file,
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
            Path uploadPath = Paths.get(this.service.getPlannerHomeFolder());
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            // Save the domain file
            Path filePath = uploadPath.resolve("domain.ddl");
            file.transferTo(filePath.toFile());
			// set domain file 
			this.service.setDomainDescriptionFile(filePath.toString());
			logger.info("Set DDL: " + this.service.getDomainDescriptionFile());

            redirectAttributes.addFlashAttribute("message",
                    "Domain Description successfully uploaded '" + file.getName() + "' to " + filePath);

        } catch (IOException e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("message",
                    "Failed to upload file: " + e.getMessage());
        }

		
		// check if model ready
		if (this.service.isReady()) {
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
    public String uploadPDL(@RequestParam("file") MultipartFile file,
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
            Path uploadPath = Paths.get(this.service.getPlannerHomeFolder());
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            // Save the problem file
            Path filePath = uploadPath.resolve("problem.pdl");
            file.transferTo(filePath.toFile());
			// set domain file 
			this.service.setProblemDescriptionFile(filePath.toString());
			logger.info("Set PDL: " + this.service.getDomainDescriptionFile());

            redirectAttributes.addFlashAttribute("message",
                    "Propblem description successfully uploaded to " + filePath);

        } catch (IOException e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("message",
                    "Failed to upload file: " + e.getMessage());
        }


		// check if model ready
		if (this.service.isReady()) {
			redirectAttributes.addFlashAttribute("mReady", "Model ready for planning! Go to the \"Plan\" tab");
		}

		// redirect 
		model.addAttribute("page", "configure");
        return "redirect:/configure";
    }

	@GetMapping("/write")
    public String showWritePage() {
        return "write";
    }

    @PostMapping("/write/submit")
    public String handleWriteSubmit(@RequestParam("modelContent") String modelContent, Model model) {
        // Save or process the modelContent as needed
        model.addAttribute("message", "Model submitted successfully!");
        return "write";
    }
}
