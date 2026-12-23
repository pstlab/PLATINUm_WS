package it.cnr.istc.platinum.ws.app.service.planning;

import java.io.IOException;
import java.nio.file.*;
import org.bson.Document;
import it.cnr.istc.platinum.ws.app.service.analytics.*;
import it.cnr.istc.platinum.ws.app.service.middleware.mqtt.JsonMappingService;
import java.util.Date;

import org.eclipse.paho.client.mqttv3.MqttException;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import it.cnr.istc.platinum.ws.app.service.ex.PlannerConfigurationException;
import it.cnr.istc.platinum.ws.app.service.middleware.mqtt.MqttBrokerService;
import it.cnr.istc.platinum.ws.app.service.ex.PlanMarchalingException;
import it.cnr.istc.pst.platinum.ai.deliberative.Planner;
import it.cnr.istc.pst.platinum.ai.deliberative.PlannerBuilder;
import it.cnr.istc.pst.platinum.ai.framework.domain.PlanDataBaseBuilder;
import it.cnr.istc.pst.platinum.ai.framework.domain.component.PlanDataBase;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.lang.ex.NoSolutionFoundException;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.lang.ex.ProblemInitializationException;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.lang.ex.SynchronizationCycleException;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.lang.plan.SolutionPlan;


/**
 * 
 */
@Service
public class PlanningService {

    @Autowired private Analytics analytics;
    @Autowired private JsonMappingService reportMapper;

    private volatile boolean planning;

    public boolean isPlanning() { return planning; }

    public synchronized SolutionPlan synthesis() throws NoSolutionFoundException, PlannerConfigurationException, PlanMarchalingException {
        return synthesis(null);
    }

    public synchronized SolutionPlan synthesis(String editedProblem)
            throws NoSolutionFoundException, PlannerConfigurationException, PlanMarchalingException {
        String domain = ddl;
        String problem = pdl;
        long start = System.nanoTime();
        String id = analytics == null ? null : analytics.begin("planning", new Document("planner", ApplicationPlanner.class.getName()));
        MeasuredSolver.reset();
        Path snapshot = null;
        planning = true;
        try {
            if (domain == null || (editedProblem == null && problem == null))
                throw new PlannerConfigurationException("Select a domain and provide a problem first");
            if (editedProblem != null && editedProblem.isBlank())
                throw new PlannerConfigurationException("Enter a PDL problem before generating a plan");
            Path workingDirectory = Files.createDirectories(Path.of(getPlannerWorkingFolder()));
            snapshot = Files.createTempDirectory(workingDirectory, "planning-inputs-");
            Path domainCopy = Files.copy(readableInput(domain, "DDL"), snapshot.resolve("domain.ddl"));
            Path problemCopy = snapshot.resolve("problem.pdl");
            if (editedProblem == null) Files.copy(readableInput(problem, "PDL"), problemCopy);
            else Files.writeString(problemCopy, editedProblem);
            if (analytics == null) return synthesize(domainCopy.toString(), problemCopy.toString());
            var inputs = new Document("domain", ReportData.file(domainCopy.toString()).append("path", domain))
                .append("problem", ReportData.file(problemCopy.toString()).append("path", problem)
                    .append("editedInPlanning", editedProblem != null));
            analytics.record("planning", id, "PLANNING_STARTED", inputs, new Document("status", "PLANNING"));
            SolutionPlan result = synthesize(domainCopy.toString(), problemCopy.toString());
            var payload = ReportData.plan(result, reportMapper);
            var metrics = payload.get("metrics", Document.class);
            metrics.putAll(MeasuredSolver.take());
            metrics.put("durationMs", ReportData.elapsed(start));
            analytics.record("planning", id, "PLANNING_COMPLETED", payload,
                new Document(metrics).append("status", "COMPLETED").append("endedAt", new Date()));
            return result;
        } catch (IOException e) {
            failed(id, start, e);
            throw new PlannerConfigurationException("Unable to snapshot planning inputs: " + e.getMessage());
        } catch (NoSolutionFoundException | PlannerConfigurationException | PlanMarchalingException | RuntimeException e) {
            failed(id, start, e);
            throw e;
        } finally {
            planning = false;
            MeasuredSolver.reset();
            if (snapshot != null) {
                try {
                    Files.deleteIfExists(snapshot.resolve("domain.ddl"));
                    Files.deleteIfExists(snapshot.resolve("problem.pdl"));
                    Files.deleteIfExists(snapshot);
                } catch (IOException e) { logger.warn("Unable to remove temporary inputs {}", snapshot, e); }
            }
        }
    }

    private void failed(String id, long start, Exception failure) {
        var metrics = MeasuredSolver.take().append("durationMs", ReportData.elapsed(start));
        if (analytics != null) analytics.record("planning", id, "PLANNING_FAILED",
            new Document(metrics).append("error", failure.toString()),
            new Document(metrics).append("status", "FAILED").append("endedAt", new Date()));
    }

    private static final Logger logger = LoggerFactory.getLogger(PlanningService.class);

    @Value("${application.home}")
    private String home;                        // application home folder

    @Value("${service.planner.working}")
	private String working;						// working folder of the planning engine

    @Value("${service.planner.config.domains}")
    private String domainFolder;                // domain folder of the planning engine

    @Value("${service.planner.config.problems}")
    private String problemFolder;               // problem folder of the planning engine

    @Autowired
    private MqttBrokerService broker;           // broker service for message publishing

    private String ddl;                         // path to DDL file

    private String pdl;                         // path to PDL file

    private SolutionPlan plan;                  // the last planned plan
    private Date time;                          // set plan update time

    /**
     * 
     */
    protected PlanningService() {
        super();
        this.ddl = null;
        this.pdl = null;
        this.plan = null;
        this.time = new Date();         // time now
    }

    /**
     * 
     * @return
     */
    public String getPlannerWorkingFolder() {
        return resolveInput(this.working).toString();
    }

    private Path resolveInput(String path) {
        return Path.of(home).toAbsolutePath().resolve(path).normalize();
    }

    private Path readableInput(String path, String kind) throws IOException {
        Path input = resolveInput(path);
        if (!Files.isRegularFile(input) || !Files.isReadable(input)) {
            throw new IOException(kind + " file is missing or unreadable: " + input
                + ". Check application.home and the mounted resources directory.");
        }
        return input;
    }

    /**
     * 
     * @param ddl
     */
    public void setDomainDescriptionFile(String ddl) {
        this.ddl = ddl == null ? null : resolveInput(ddl).toString();
    }

    /**
     * 
     * @return
     */
    public String getDomainDescriptionFile() {
        return this.ddl;
    }

    /**
     * 
     * @return
     */
    public String getDomainFolder() {
        return resolveInput(this.domainFolder).toString();
    }

    /**
     * 
     * @return
     */
    public String getProblemFolder() {
        return resolveInput(this.problemFolder).toString();
    }

    /**
     * 
     * @param pdl
     */
    public void setProblemDescriptionFile(String pdl) {
        this.pdl = pdl == null ? null : resolveInput(pdl).toString();
    }

    /**
     * 
     * @return
     */
    public String getProblemDescriptionFile() {
        return this.pdl;
    }

    /**
     * 
     * @return
     */
    public boolean isReady() {
        return this.ddl != null && this.pdl != null;
    }

    /**
     * 
     * @return
     */
    public SolutionPlan getSolutionPlan() { 
        return this.plan;
    }

    /**
     * 
     * @return
     */
    public Date getTime() {
        return time;
    }

    /**
     * 
     */
    public void clear() {
        this.ddl = null;
        this.pdl = null;
        this.plan = null;
        // update time
        this.time = new Date();
    }

    /**
     * 
     * @return
     * @throws NoSolutionFoundException
     * @throws PlannerConfigurationException
     * @throws PlanMarchalingException
     */
    private SolutionPlan synthesize(String domain, String problem) throws NoSolutionFoundException, PlannerConfigurationException, PlanMarchalingException {

        // check if ready
        if (domain != null && problem != null) {

            try {

                // get domain file
                logger.debug("Create a plan database structure from the current DDL and PDL");
                PlanDataBase pdb = PlanDataBaseBuilder.createAndSet(domain, problem);
                logger.debug("Create a default planning instance.");
                // use default application planner
			    Planner planner = PlannerBuilder.createAndSet(ApplicationPlanner.class, pdb);
                logger.debug("Start the planning process");
                
                // plan and set current solution
                this.plan = planner.plan();
                // update time
                this.time = new Date();

                try {

                    // publish plan to broker
                    if (this.broker.connect()) {

                        // publish the plan through the broker
                        logger.debug("Publishing plan to topic \"" + this.broker.getTopicSynthesis() + "\"");
                        this.broker.publish(
                            this.broker.getTopicSynthesis(), 
                            plan);
                    }
                    
                } catch (MqttException | IOException ex) {
                    logger.warn("Errrow while contacting the MQTT broker {}", ex.getMessage());

                } finally {
                    // disconnect the broker
                    this.broker.disconnect();
                }

            } catch (SynchronizationCycleException | ProblemInitializationException ex) {
                logger.error("Unable to create a plan database structure: " + ex.getMessage());
                throw new PlannerConfigurationException(ex.getMessage());
            }
        }

        // get computed solution plan
        return this.plan;
    }
}    
