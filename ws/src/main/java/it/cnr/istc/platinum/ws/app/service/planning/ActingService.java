package it.cnr.istc.platinum.ws.app.service.planning;


import org.slf4j.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import it.cnr.istc.platinum.ws.app.service.ex.PlannerConfigurationError;
import it.cnr.istc.platinum.ws.app.service.middleware.mqtt.MqttBrokerService;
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
     * @throws InterruptedException
     * @throws PlannerConfigurationError
     */
    public void start() throws InterruptedException, PlannerConfigurationError {

        // check if an instance has been created
        if (this.agent == null) {
            // create instance
            logger.info("Instantiate agent on the default ocnfiguration file");
            // create agent instance
            this.agent = new GoalOrientedActingAgent(this.cfgFilePath);
        }

        try {

            // check if start is really necessary 
            if (this.agent.getStatus().equals(ActingAgentStatus.OFFLINE)) {

                logger.info("Start goal oriented agent on the current acting context (blocking call)");
                // start agent process - blocking call
                this.agent.start();
                // setup agent - blocking call
                this.agent.initialize();
                logger.info("Agent started and ready to receive task requets ");

            } else {

                logger.debug("Agent currently running and already initialized");
            }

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
     * @throws InterruptedException
     * @throws PlannerConfigurationError
     */
    public void stop() throws InterruptedException, PlannerConfigurationError {

       try {

            // stop acting agent process
            this.agent.stop();

       } catch (PlatformException ex) {

            logger.error("Error while stopping the agent... clear agent and throw exception");
            // throw exception
            throw new PlannerConfigurationError(ex.getMessage());

       } finally {
            // clear the agent structure
            this.agent.clear();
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
