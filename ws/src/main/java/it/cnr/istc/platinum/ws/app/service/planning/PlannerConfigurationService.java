package it.cnr.istc.platinum.ws.app.service.planning;

import java.io.IOException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import it.cnr.istc.pst.platinum.ai.framework.microkernel.lang.plan.SolutionPlan;

/**
 * 
 */
@Service
public class PlannerConfigurationService {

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

    private SolutionPlan plan;                   // the last planned plan

    /**
     * 
     */
    protected PlannerConfigurationService() {
        super();
        this.ddl = null;
        this.pdl = null;
        this.plan = null;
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
     * @param plan
     */
    public void setPlan(SolutionPlan plan) {
        this.plan = plan;
    }

    /**
     * 
     */
    public void clear() {
        this.ddl = null;
        this.pdl = null;
        this.plan = null;
    }

    /**
     * 
     * @param rawOutput
     * @return
     * @throws IOException
     */
    public JsonNode plan2json() throws IOException {

        // prepare JSON node with an empty object
        JsonNode jnode = this.mapper.readTree("{}");
        // check if a plan is available
        if (this.plan != null) {
            // Fix missing quotes around keys like: observations: [] ➜ "observations": []
            String fixed = this.plan.toString()
                .replaceAll("(?m)(^|\\s)([a-zA-Z0-9_]+):", "\"$2\":")
                .replaceAll(",\\s*]", "]")    // Remove trailing commas in arrays
                .replaceAll(",\\s*}", "}");   // Remove trailing commas in objects

            // get json node
            jnode = this.mapper.readTree(fixed);
        }

        // get the node
        return jnode;
    }
}
