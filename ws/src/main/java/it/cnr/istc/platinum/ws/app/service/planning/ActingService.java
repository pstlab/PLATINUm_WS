package it.cnr.istc.platinum.ws.app.service.planning;


import org.slf4j.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import it.cnr.istc.platinum.ws.app.service.ex.PlannerConfigurationError;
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

    @Value("${service.acting.config.home}")
    private String home;

    @Value("${service.acting.config.agent}")
    private String cfgFilePath;

    private GoalOrientedActingAgent agent;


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
    public ActingAgentStatus getAgentStatus() {
        return this.agent.getStatus();
    }

    /**
     * 
     */
    public void initialize() {

        logger.info("Instantiate agent on the default ocnfiguration file");
        // create agent instance
        this.agent = new GoalOrientedActingAgent(this.cfgFilePath);
        logger.info("agent instantiated and in " + this.agent.getStatus() + " state");
    }

    /**
     * 
     * @throws InterruptedException
     * @throws PlannerConfigurationError
     */
    public void start() throws InterruptedException, PlannerConfigurationError {

        try {
            
            logger.info("Start goal oriented acting agent");
            // start agent process
            this.agent.start();
            // setup agent
            this.agent.initialize();
            logger.info("Agent started and ready to receive task requets ");

        } catch (PlatformException | SynchronizationCycleException ex) {
            logger.error("Error while starting the agent... clear agent and throw exception");
            // clear agent configuration
            this.agent.clear();
            // throw exception
            throw new PlannerConfigurationError(ex.getMessage());
        }
    }

    /**
     * 
     * @param task
     */
    public void buffer(AgentTaskDescription task) {

        logger.info("Buffering task request\n" + task + "\n");
        this.agent.buffer(task);
        logger.debug("... task buffered");
    }
}
