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
        return this.home + this.cfgFilePath;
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

        // check if an acting agent is running
        if (this.agent != null) {

            try 
            {
                // stop running processes
                logger.debug("Close existing running agent instance");
                // check agent status to restore RUNNING state
                ActingAgentStatus status = this.agent.getStatus();
                if (status.equals(ActingAgentStatus.FAILURE)) {
                    // clear the agent process
                    this.agent.clear();
                }

                // check agent to restore OFFLINE state
                if (status.equals(ActingAgentStatus.READY) || 
                    status.equals(ActingAgentStatus.RUNNING)) {
                    // stop the agent process
                    this.agent.stop();
                }

            } catch (InterruptedException | PlatformException ex) {
                // throw exception for the moment
                throw new PlannerConfigurationException("Interruption or platform communication issues while clearing/stopping the running acting instance:\n" + ex.getMessage());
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
        this.setup(this.getAgentConfigFilePath());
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

        // get agent status
        ActingAgentStatus status = this.agent.getStatus();
        try 
        {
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
                logger.warn("Agent running and already initialized");
                throw new PlannerConfigurationException("Agent running and already initialized");
            }

        } catch (PlatformException | SynchronizationCycleException ex) {
            
            try {

                // clear the status of the agent
                logger.warn("Error while starting the agent.");
                // check agent status
                if (status.equals(ActingAgentStatus.FAILURE)) {
                    // clear the agent process
                    this.agent.clear();
                }

                // check agent to restore OFFLINE state
                if (status.equals(ActingAgentStatus.READY) || 
                    status.equals(ActingAgentStatus.RUNNING)) {
                    // stop the agent process
                    this.agent.stop();
                }

            } catch(PlatformException exx) {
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
     */
    public void stop() throws InterruptedException, PlannerConfigurationException {

        // check if an agent has been setup
        if (this.agent == null) {
            throw new PlannerConfigurationException("No agent setup yet. Please configure the acting agent before stopping it...");
        }
        
        // get agent status
        ActingAgentStatus status = this.agent.getStatus();
        try 
        {
            // check failure state for clearing data
            if (status.equals(ActingAgentStatus.FAILURE)) {
                // clear the agent process
                this.agent.clear();
            }


            // check agent status
            if (status.equals(ActingAgentStatus.RUNNING) || 
                status.equals(ActingAgentStatus.READY)) {

                // stop acting agent process
                this.agent.stop();

            } else {

                // throw exception to 
                logger.debug("Agent currently in execution, cannot be stopped");
                throw new PlannerConfigurationException("Agent currently in execution, cannot be stopped");
            }

       } catch (PlatformException ex) {
            // issue contacting the platform
            logger.warn("Error while contacting the platform:\n" + ex.getMessage());
            throw new PlannerConfigurationException("Error while contacting the platform:\n" + ex.getMessage());

       } finally {
            // clear agent data structure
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
