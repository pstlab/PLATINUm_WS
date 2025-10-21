package it.cnr.istc.platinum.ws.app.service.planning;

import java.io.IOException;
import java.util.Date;

import org.slf4j.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import it.cnr.istc.platinum.ws.app.service.ex.PlannerConfigurationError;
import it.cnr.istc.platinum.ws.app.service.ex.PlannerMarchalingException;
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

    @Autowired
    private ObjectMapper mapper;

    @Value("${service.planner.config.home}")
	private String home;						// home folder of the planning engine

    @Value("${service.planner.config.domains}")
    private String domainFolder;                // domain folder of the planning engine

    @Value("${service.planner.config.problems}")
    private String problemFolder;               // problem folder of the planning engine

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
    public String getPlannerHomeFolder() {
        return this.home;
    }

    /**
     * 
     * @param ddl
     */
    public void setDomainDescriptionFile(String ddl) {
        this.ddl = ddl;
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
        return domainFolder;
    }

    /**
     * 
     * @return
     */
    public String getProblemFolder() {
        return problemFolder;
    }

    /**
     * 
     * @param pdl
     */
    public void setProblemDescriptionFile(String pdl) {
        this.pdl = pdl;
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
     * @throws IOException 
     */
    public ObjectNode getSolutionPlan() throws IOException {
        // return JSON formatted solution plan if any
        if (this.plan != null) {
            // plan node
            return ServiceUtils.plan2json(this.mapper, this.plan);
        } else {

            // empty object node
            return this.mapper.createObjectNode();
        }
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
     * @throws PlannerConfigurationError
     * @throws PlannerMarchalingException
     */
    public ObjectNode synthesis() throws NoSolutionFoundException, PlannerConfigurationError, PlannerMarchalingException {

        // prepare solution
        ObjectNode jnode = null;
        // check if ready
        if (this.isReady()) {

            try {

                // get domain file
                logger.debug("Create a plan database structure from the current DDL and PDL");
                PlanDataBase pdb = PlanDataBaseBuilder.createAndSet(this.ddl, this.pdl);
                logger.debug("Create a default planning instance.");
                // use default planner configuration of PLATINUm
			    Planner planner = PlannerBuilder.createAndSet(Planner.class, pdb);
                logger.debug("Start the planning process");
                
                // plan and set current solution
                this.plan = planner.plan();
                // update time
                this.time = new Date();

                // set result plan 
                jnode = ServiceUtils.plan2json(this.mapper, this.plan);
                logger.info("Solution plan found after " + plan.getSolvingTime() + " mseconds\n" + jnode.toPrettyString());

            } catch (SynchronizationCycleException | ProblemInitializationException ex) {
                logger.error("Unable to create a plan database structure: " + ex.getMessage());
                throw new PlannerConfigurationError(ex.getMessage());
            } catch (IOException ex) {
                logger.warn("Error converting plan to JSON format: " + ex.getMessage());
                throw new PlannerMarchalingException(ex.getMessage());
            }
        }

        // get solution
        return jnode;
    }
}    
