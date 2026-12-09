package it.cnr.istc.platinum.ws.app.service.planning;

import java.io.IOException;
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
        return this.home + this.working;
    }

    /**
     * 
     * @param ddl
     */
    public void setDomainDescriptionFile(String ddl) {
        this.ddl = ddl == null ? null : java.nio.file.Paths.get(this.home).resolve(ddl).normalize().toString();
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
        return this.home + this.domainFolder;
    }

    /**
     * 
     * @return
     */
    public String getProblemFolder() {
        return this.home + this.problemFolder;
    }

    /**
     * 
     * @param pdl
     */
    public void setProblemDescriptionFile(String pdl) {
        this.pdl = pdl == null ? null : java.nio.file.Paths.get(this.home).resolve(pdl).normalize().toString();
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
    public SolutionPlan synthesis() throws NoSolutionFoundException, PlannerConfigurationException, PlanMarchalingException {

        // check if ready
        if (this.isReady()) {

            try {

                // get domain file
                logger.debug("Create a plan database structure from the current DDL and PDL");
                PlanDataBase pdb = PlanDataBaseBuilder.createAndSet(this.ddl, this.pdl);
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
