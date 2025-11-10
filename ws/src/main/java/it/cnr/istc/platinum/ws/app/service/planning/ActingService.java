package it.cnr.istc.platinum.ws.app.service.planning;


import java.util.concurrent.atomic.AtomicLong;

import org.slf4j.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;

import it.cnr.istc.platinum.ws.app.service.ex.PlannerConfigurationException;
import it.cnr.istc.platinum.ws.app.service.middleware.mqtt.JsonMappingService;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.lang.ex.SynchronizationCycleException;
import it.cnr.istc.pst.platinum.control.acting.ActingAgentStatus;
import it.cnr.istc.pst.platinum.control.acting.GoalOrientedActingAgent;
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

    private GoalOrientedActingAgent agent;

    @Autowired
    private JsonMappingService mapper;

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
        return this.home + this.working;
    }

    /**
     * 
     * @return
     */
    public String getAgentConfigFilePath() {
        return this.cfgFilePath;
    }

    /**
     * Return acting agent status
     * @return
     */
    public ActingAgentStatus getStatus() {
        // check agent status
        if (this.agent == null) {
            return ActingAgentStatus.OFFLINE;
        } else {
            return this.agent.getStatus();
        }
    }

    /**
     * This method creates a new instance of goal oriented acting agent. It loads configuration parameters (e.g. the acting model) from the INPUT configuration file
     * 
     * Note: This method is non-blocking so the control is returned after checking the status of the underlying agent
     * 
     * @param cfgFile
     * @throws PlannerConfigurationException
     */
    public void setup(String cfgFile) throws PlannerConfigurationException {


        // check if agent was previously created 
        if (this.agent != null) {
            // check if the agent is not being executed
            ActingAgentStatus status = this.agent.getStatus();
            if (status.equals(ActingAgentStatus.RUNNING) || 
                status.equals(ActingAgentStatus.READY) || 
                status.equals(ActingAgentStatus.FAILURE)) {
                
                try {

                    // stop the agent
                    this.agent.stop();
                    this.agent.clear();
                    
                } catch (InterruptedException ex) {
                    throw new PlannerConfigurationException("Interruption while stopping the acting agent");

                } catch (PlatformException ex) {
                    throw new PlannerConfigurationException("Error while contacting the platform:\n" + ex.getMessage());
                }

            }  else {
                // agent cannot be stopped because is performing some operation
                throw new PlannerConfigurationException("Agent in state [" + status + "] cannot be stopped.. wait for ongoing operations to be completed");
            }
        }

        // create instance
        logger.info("Instantiate an agent on the configuration file [" + cfgFile + "]");
        // create agent instance
        this.agent = new GoalOrientedActingAgent(cfgFile);
    }


    /**
     * This method creates a new instance of goal oriented acting agent. It loads configuration parameters (e.g. the acting model) from the DEFAULT configuration file
     * 
     * Note: This method is non-blocking so the control is returned after checking the status of the underlying agent
     * 
     * @param cfgFile
     * @throws PlannerConfigurationException
     */
    public void setup() throws PlannerConfigurationException {
        // just call the setup using the default file
        this.setup(this.cfgFilePath);
    }

    /**
     * 
     * @throws InterruptedException
     * @throws PlannerConfigurationException
     */
    public void start() throws InterruptedException, PlannerConfigurationException {

        // check if an agent has been setup
        if (this.agent == null) {
            throw new PlannerConfigurationException("No agent setup yet. Please configure the acting agent before starting it...");
        }

        try {

            // get agent status
            ActingAgentStatus status = this.agent.getStatus();
            // check if start is really necessary 
            if (status.equals(ActingAgentStatus.OFFLINE)) {

                logger.info("Start goal oriented agent on the current acting context (blocking call)");
                // start agent process - blocking call
                this.agent.start();
                // setup agent - blocking call
                this.agent.initialize();
                logger.info("Agent started and ready to receive task requets ");

            } else {

                // agent already running and ready to receive goals
                throw new PlannerConfigurationException("Agent running and already initialized");
            }

        } catch (PlatformException | SynchronizationCycleException ex) {
            
            try {

                logger.error("Error while starting the agent... clear agent and throw exception");
                // stop agent
                this.agent.stop();
            } catch(PlatformException exx) {
                logger.warn("Error while contacting the platform:\n" + exx.getMessage());
            }

            // clear agent configuration
            this.agent.clear();
            // throw exception
            throw new PlannerConfigurationException(ex.getMessage());
        }
    }

    /**
     * 
     * @throws InterruptedException
     * @throws PlannerConfigurationException
     */
    public void stop() throws InterruptedException, PlannerConfigurationException {

        // check if an agent has been setup
        if (this.agent == null) {
            throw new PlannerConfigurationException("No agent setup yet. Please configure the acting agent before stopping it...");
        }

       try {

            // get agent status
            ActingAgentStatus status = this.agent.getStatus();
            // check agent status
            if (status.equals(ActingAgentStatus.RUNNING) || 
                status.equals(ActingAgentStatus.READY) || 
                status.equals(ActingAgentStatus.FAILURE)) {

                // stop acting agent process
                this.agent.stop();
            }

       } catch (PlatformException ex) {
            // issue contacting the platform
            logger.warn("Error while contacting the platform:\n" + ex.getMessage());
            throw new PlannerConfigurationException("Error while contacting the platform:\n" + ex.getMessage());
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
