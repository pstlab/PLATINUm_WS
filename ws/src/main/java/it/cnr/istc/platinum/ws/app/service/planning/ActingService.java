package it.cnr.istc.platinum.ws.app.service.planning;


import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicLong;

import org.eclipse.paho.client.mqttv3.MqttException;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;

import it.cnr.istc.platinum.ws.app.service.ex.PlannerConfigurationException;
import it.cnr.istc.platinum.ws.app.service.middleware.mqtt.JsonMappingService;
import it.cnr.istc.platinum.ws.app.service.middleware.mqtt.MqttBrokerService;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.lang.ex.SynchronizationCycleException;
import it.cnr.istc.pst.platinum.control.acting.ActingAgentStatus;
import it.cnr.istc.pst.platinum.control.lang.AgentTaskDescription;
import it.cnr.istc.pst.platinum.control.lang.ex.PlatformException;

/**
 * 
 */
@Service
public class ActingService {

    private static final Logger logger = LoggerFactory.getLogger(PlanningService.class);
    private static final AtomicLong TASK_ID = new AtomicLong(0);

    @Value("${application.home}")
    private String home;                                 // application home folder

    @Value("${service.acting.working}")
    private String working;                             // working directory of the acting service

    @Value("${service.acting.config.agent}")
    private String cfgFilePath;

private volatile MonitoredActingAgent agent;
private volatile JsonNode lastExecution;
private volatile String loadedModel;
private volatile String loadedModelDigest;
@Autowired private PlanningService planning;
@Autowired private it.cnr.istc.platinum.ws.app.service.analytics.Analytics analytics;

public JsonNode getLastExecution() {
    MonitoredActingAgent current = agent;
    JsonNode result = current == null ? lastExecution : current.getLastExecution();
    return result == null ? null : result.deepCopy();
}

public JsonNode getModelInfo() {
    var result = new com.fasterxml.jackson.databind.ObjectMapper().createObjectNode();
    String selected = planning.getDomainDescriptionFile();
    result.put("selected", selected);
    result.put("loaded", loadedModel);
    boolean changed = false;
    if (loadedModel != null) {
        try { changed = !loadedModel.equals(selected) || !loadedModelDigest.equals(digest(java.nio.file.Files.readAllBytes(java.nio.file.Path.of(selected)))); }
        catch (Exception ex) { changed = true; }
    }
    result.put("requiresSetup", loadedModel == null || changed);
    return result;
}

private static String digest(byte[] bytes) {
    try { return java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(bytes)); }
    catch (java.security.NoSuchAlgorithmException ex) { throw new IllegalStateException(ex); }
}

// Snapshot the selected DDL so later uploads cannot silently change a running agent.
String prepareSelectedModel(String configuration) throws PlannerConfigurationException {
    String selected = planning.getDomainDescriptionFile();
    if (selected == null) throw new PlannerConfigurationException("Select a domain in Model setup before setting up the acting agent.");
    try {
        byte[] domain = java.nio.file.Files.readAllBytes(java.nio.file.Path.of(selected));
        var properties = new java.util.Properties();
        try (var input = java.nio.file.Files.newInputStream(java.nio.file.Path.of(configuration))) { properties.load(input); }
        resolvePlatformMapping(properties);
        var folder = Path.of(getAgentWorkingFolder());
        java.nio.file.Files.createDirectories(folder);
        var snapshot = folder.resolve("active-model.ddl");
        java.nio.file.Files.write(snapshot, domain);
        properties.setProperty("model", snapshot.toString());
        var generated = folder.resolve("active-agent.properties");
        try (var output = java.nio.file.Files.newOutputStream(generated)) { properties.store(output, "Acting configuration using the selected Model setup domain"); }
        loadedModel = selected;
        loadedModelDigest = digest(domain);
        return generated.toString();
    } catch (java.io.IOException ex) {
        throw new PlannerConfigurationException("Unable to load the selected domain or agent configuration: " + ex.getMessage());
    }
}


    private Path resolveDeploymentPath(String path) {
        return Path.of(home).toAbsolutePath().resolve(path).normalize();
    }

    public Path getUploadedPlatformMappingPath() {
        return Path.of(getAgentWorkingFolder()).resolve("mqtt_middleware.xml");
    }

    private void resolvePlatformMapping(java.util.Properties properties) throws java.io.IOException {
        if (properties.getProperty("platform", "").isBlank()) return;

        String configured = properties.getProperty("platform_config_file", "").trim();
        Path uploaded = getUploadedPlatformMappingPath();
        Path mapping = configured.isEmpty() ? uploaded : resolveDeploymentPath(configured);
        // The default mapping lives in the same deployment directory used by uploads.
        if (mapping.getFileName() != null && mapping.getFileName().equals(uploaded.getFileName())
                && !Files.exists(mapping)) {
            mapping = uploaded;
        }
        if (!Files.isRegularFile(mapping) || !Files.isReadable(mapping)) {
            throw new java.io.IOException("Platform mapping is missing or unreadable: " + mapping
                + ". Upload the deployment mapping or set platform_config_file to a readable deployment path.");
        }
        properties.setProperty("platform_config_file", mapping.toString());
    }

    @Autowired
    private JsonMappingService mapper;

    @Autowired
    private MqttBrokerService broker;

    @Autowired
    private it.cnr.istc.platinum.ws.app.service.middleware.mqtt.ActingMonitorService monitor;

    /**
     * 
     */
    protected ActingService() {
        super();
    }

    /**
     * 
     * @return
     */
    public String getAgentWorkingFolder() {
        return resolveDeploymentPath(working).toString();
    }

    /**
     * 
     * @return
     */
    public String getAgentConfigFilePath() {
        return resolveDeploymentPath(cfgFilePath).toString();
    }

    /**
     * Return acting agent status
     * @return
     */
    public JsonNode getExecutingGoal() {
        MonitoredActingAgent current = this.agent;
        return current == null ? null : current.getExecutingGoal();
    }

    public ActingAgentStatus getStatus() {
        MonitoredActingAgent current = this.agent;
        return current == null ? ActingAgentStatus.OFFLINE : current.getStatus();
    }

    /**
     * This method creates a new instance of goal oriented acting agent. It loads configuration parameters (e.g. the acting model) from the INPUT configuration file
     * 
     * Note: This method is non-blocking so the control is returned after checking the status of the underlying agent
     * 
     * @param cfgFile
     * @throws PlannerConfigurationException
     * @throws PlatformException 
     */
    public void setup(String cfgFile) throws PlannerConfigurationException, PlatformException {
        if (getStatus() != ActingAgentStatus.OFFLINE && getStatus() != ActingAgentStatus.READY && getStatus() != ActingAgentStatus.RUNNING)
            throw new PlannerConfigurationException("Stop the agent before changing its model while a goal is active.");
        if (planning.getDomainDescriptionFile() == null)
            throw new PlannerConfigurationException("Select a domain in Model setup first.");
        this.monitor.clearPending();

        // check if an acting agent is running
        if (this.agent != null) {

            try {

                // stop running processes
                logger.debug("Close existing running agent instance");
                // check agent status to restore RUNNING state
                ActingAgentStatus status = this.agent.getStatus();

                // check agent to restore OFFLINE state
                if (status.equals(ActingAgentStatus.READY) || 
                    status.equals(ActingAgentStatus.RUNNING)) {
                    // stop the agent process
                    this.agent.stop();
                }

            } catch (InterruptedException ex) {
                // throw exception for the moment
                throw new PlannerConfigurationException("Interruption or platform communication issues while clearing/stopping the running acting instance:\n" + ex.getMessage());

            } finally {

                // disconnect from broker if necessary 
                this.broker.disconnect();
                this.lastExecution = this.agent.getLastExecution();
                this.agent = null;
                this.loadedModel = null;
                this.loadedModelDigest = null;
            }
        }


        try {

            cfgFile = prepareSelectedModel(cfgFile);
            // connect to broker - connection is mandatory for the acting service
            if (!this.broker.connect()) {
                throw new PlannerConfigurationException("Error while connecting to MQTT broker instance (mandatory for acting service)");
            }

            // create instance
            logger.info("Instantiate an agent on the configuration file [" + cfgFile + "]");
            // create agent instance
            this.monitor.resetSession();
            this.agent = new MonitoredActingAgent(cfgFile, this.mapper);
            this.agent.configureAnalytics(analytics, cfgFile, loadedModel);
            this.lastExecution = null;

        } catch (MqttException | RuntimeException | PlannerConfigurationException ex) {
            this.broker.disconnect();
            loadedModel = null;
            loadedModelDigest = null;
            throw new PlannerConfigurationException("Unable to prepare acting agent: " + ex.getMessage());
        }
    }


    /**
     * This method creates a new instance of goal oriented acting agent. It loads configuration parameters (e.g. the acting model) from the DEFAULT configuration file
     * 
     * Note: This method is non-blocking so the control is returned after checking the status of the underlying agent
     * 
     * @param cfgFile
     * @throws PlannerConfigurationException
     * @throws PlatformException 
     */
    public void setup() throws PlannerConfigurationException, PlatformException {
        // just call the setup using the default file
        this.setup(this.getAgentConfigFilePath());
    }

    /**
     * 
     * @throws InterruptedException
     * @throws PlannerConfigurationException
     * @throws PlatformException 
     * @throws SynchronizationCycleException 
     */
    public void start() throws InterruptedException, PlannerConfigurationException, PlatformException, SynchronizationCycleException {

        // check if an agent has been setup
        if (this.agent == null) {
            throw new PlannerConfigurationException("No agent setup yet. Please configure the acting agent before starting it...");
        }

        // get agent status
        ActingAgentStatus status = this.agent.getStatus();
        try {

            // check if start is really necessary 
            if (status.equals(ActingAgentStatus.OFFLINE)) {

                logger.info("Start goal oriented agent on the current acting context (blocking call)");
                
                // start agent process - blocking call
                this.monitor.resetSession();
                this.agent.start();
                // setup agent - blocking call
                this.agent.initialize();
                logger.info("Agent started and ready to receive task requets ");


            } else {

                // agent already running and ready to receive goals
                logger.warn("Agent running and already initialized");
                //throw new PlannerConfigurationException("Agent running and already initialized");
            }

        } catch (InterruptedException ex) {
            
            try {

                // clear the status of the agent
                logger.warn("Error while starting the agent.");

                // check agent to restore OFFLINE state
                if (status.equals(ActingAgentStatus.READY) || 
                    status.equals(ActingAgentStatus.RUNNING)) {
                    // stop the agent process
                    this.agent.stop();
                }

            } catch(InterruptedException exx) {
                logger.warn("Error while contacting the platform:\n" + exx.getMessage());
            }

            // throw exception
            throw new PlannerConfigurationException("Error while starting the agent:\n" + ex.getMessage());
        }
    }

    /**
     * 
     * @throws InterruptedException
     * @throws PlannerConfigurationException
     * @throws PlatformException 
     */
    public void stop() throws InterruptedException, PlannerConfigurationException, PlatformException {
        this.monitor.clearPending();

        // check if an agent has been setup
        if (this.agent == null) {
            throw new PlannerConfigurationException("No agent setup yet. Please configure the acting agent before stopping it...");
        }
        
        try {

            // stop acting agent process
            this.agent.stop();

       } catch (InterruptedException ex) {
            // issue contacting the platform
            logger.warn("Error while contacting the platform:\n" + ex.getMessage());
            throw new PlannerConfigurationException("Error while contacting the platform:\n" + ex.getMessage());

       } finally {

            // ensure close connection with the broker 
            this.broker.disconnect();
            // Preserve the terminal outcome after Stop, including interruption.
            this.lastExecution = this.agent.getLastExecution();
            this.loadedModel = null;
            this.loadedModelDigest = null;
            this.agent = null;
       }
    }       

    /**
     * 
     * @param task
     */
    public void buffer(JsonNode tnode) {

        // conver JSON node to task description
        AgentTaskDescription task = this.mapper.json2task(TASK_ID.getAndIncrement(), tnode);
        // buffer goal
        this.agent.buffer(task);
        logger.info("Task request buffered\n" + task + "\n");
    }
}
