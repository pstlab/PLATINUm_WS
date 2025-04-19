package it.cnr.istc.platinum.ws.app.service.planning;

import java.io.IOException;
import java.util.Date;

import org.slf4j.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import it.cnr.istc.platinum.ws.app.service.planning.ex.PlannerConfigurationError;
import it.cnr.istc.platinum.ws.app.service.planning.ex.PlannerMarchalingException;
import it.cnr.istc.platinum.ws.triffid.DefaultPlanner;
import it.cnr.istc.pst.platinum.ai.deliberative.Planner;
import it.cnr.istc.pst.platinum.ai.deliberative.PlannerBuilder;
import it.cnr.istc.pst.platinum.ai.framework.domain.PlanDataBaseBuilder;
import it.cnr.istc.pst.platinum.ai.framework.domain.component.PlanDataBase;
import it.cnr.istc.pst.platinum.ai.framework.domain.component.Token;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.ConstraintCategory;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.lang.ex.NoSolutionFoundException;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.lang.ex.ProblemInitializationException;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.lang.ex.SynchronizationCycleException;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.lang.plan.SolutionPlan;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.lang.plan.Timeline;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.lang.relations.Relation;


/**
 * 
 */
@Service
public class PlannerConfigurationService {

    private static final Logger logger = LoggerFactory.getLogger(PlannerConfigurationService.class);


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
    protected PlannerConfigurationService() {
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
     */
    public SolutionPlan getSolutionPlan() {
        return plan;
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
        ObjectNode jnode = this.mapper.createObjectNode();
        // check if ready
        if (this.isReady()) {

            try {

                // get domain file
                logger.debug("Create a plan database structure from the current DDL and PDL");
                PlanDataBase pdb = PlanDataBaseBuilder.createAndSet(this.ddl, this.pdl);
                logger.debug("Create a default planning instance.");
			    Planner planner = PlannerBuilder.createAndSet(DefaultPlanner.class, pdb);
                logger.debug("Start the planning process");
                
                // plan and set current solution
                this.plan = planner.plan();
                // update time
                this.time = new Date();

                // set result plan 
                jnode = this.plan2json();
                logger.debug("Solution plan found after " + plan.getSolvingTime() + " mseconds\n" + jnode.toPrettyString());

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

    /**
     * 
     * @param rawOutput
     * @return
     * @throws IOException
     */
    public ObjectNode plan2json() throws IOException {

        // prepare empty JSON node with an empty object
        ObjectNode jnode = this.mapper.createObjectNode();
        // check if a plan is available
        if (this.plan != null) {

            // create the root node of the json object
            jnode = this.mapper.createObjectNode();
            // put object data
            jnode.put("horizon", this.plan.getHorizon());
            // array node for makespan
            ArrayNode makespan = this.mapper.createArrayNode();
            makespan.add(this.plan.getMakespan()[0]);
            makespan.add(this.plan.getMakespan()[1]);
            jnode.set("makespan", makespan);
            jnode.put("controllability", this.plan.getPlanControllabilityType().toString());
            jnode.put("solving_time", this.plan.getSolvingTime());
            
            // create array nodes for timelines
            ArrayNode timelines = this.mapper.createArrayNode();
            for (Timeline tl : this.plan.getTimelines()) {
                // crate object
                ObjectNode tnode = this.mapper.createObjectNode();
                tnode.put("name", tl.getName());

                // create tokens
                ArrayNode tokens = this.mapper.createArrayNode();
                for (Token tk : tl.getTokens()) {

                    // create token object node
                    ObjectNode tknode = this.mapper.createObjectNode();
                    // set token id
                    tknode.put("id", tk.getId()); 
                    // set signature
                    tknode.put("signature", tk.getPredicate().getGroundSignature());

                    // create array object
                    ArrayNode snode = this.mapper.createArrayNode();
                    snode.add(tk.getInterval().getStartTime().getLowerBound());
                    snode.add(tk.getInterval().getStartTime().getUpperBound());
                    // set start bound
                    tknode.set("start", snode);

                    // create array object
                    ArrayNode dnode = this.mapper.createArrayNode();
                    dnode.add(tk.getInterval().getDurationLowerBound());
                    dnode.add(tk.getInterval().getDurationUpperBound());
                    // set duration
                    tknode.set("duration", dnode);                    

                    // create array object
                    ArrayNode enode = this.mapper.createArrayNode();
                    enode.add(tk.getInterval().getEndTime().getLowerBound());
                    enode.add(tk.getInterval().getEndTime().getUpperBound());
                    // set end time
                    tknode.set("end", enode);

                    // add token node to array
                    tokens.add(tknode);
                }

                // add tokens to timeline
                tnode.set("tokens", tokens);
                // add timeline node
                timelines.add(tnode);
            }


            // create array nodes for relations
            ArrayNode relations = this.mapper.createArrayNode();
            for (Relation rel : this.plan.getRelations()) {
                // check relation type
                if (rel.getType().getCategory().equals(ConstraintCategory.TEMPORAL_CONSTRAINT)) {
                   
                    // create object
                    ObjectNode rnode = this.mapper.createObjectNode();
                    // set attributes
                    rnode.put("reference", rel.getReference().getToken().getId());
                    rnode.put("target", rel.getTarget().getToken().getId());
                    rnode.put("constraint", rel.getConstraint().getLabel());
                    // add relation 
                    relations.add(rnode);
                }
              
             }

            // set timelines to root node
            jnode.set("timelines", timelines);
            // set relations to root node
            jnode.set("relations", relations);
        }

        // get the node
        return jnode;
    }
    
}    
