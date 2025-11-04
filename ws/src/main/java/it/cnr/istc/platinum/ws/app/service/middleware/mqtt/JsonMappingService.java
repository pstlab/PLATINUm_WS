package it.cnr.istc.platinum.ws.app.service.middleware.mqtt;

import java.io.IOException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import it.cnr.istc.pst.platinum.ai.framework.domain.component.Token;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.ConstraintCategory;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.lang.plan.SolutionPlan;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.lang.plan.Timeline;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.lang.relations.Relation;

/**
 * 
 */
@Service
public class JsonMappingService {

    @Autowired
    private ObjectMapper mapper;

    /**
     * 
     * @return
     */
    public ObjectNode createObjectNode() {
        // create empty object node
        return this.mapper.createObjectNode();
    }
    
    /**
     * 
     * @param plan
     * @return
     * @throws IOException
     */
    public ObjectNode plan2json(SolutionPlan plan) throws IOException {

        // prepare empty JSON node with an empty object
        ObjectNode jnode = this.mapper.createObjectNode();
        // create the root node of the json object
        jnode = this.mapper.createObjectNode();
        // put object data
        jnode.put("horizon", plan.getHorizon());
        // array node for makespan
        ArrayNode makespan = this.mapper.createArrayNode();
        makespan.add(plan.getMakespan()[0]);
        makespan.add(plan.getMakespan()[1]);
        jnode.set("makespan", makespan);
        jnode.put("controllability", plan.getPlanControllabilityType().toString());
        jnode.put("solving_time", plan.getSolvingTime());
        
        // create array nodes for timelines
        ArrayNode timelines = this.mapper.createArrayNode();
        for (Timeline tl : plan.getTimelines()) {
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
        for (Relation rel : plan.getRelations()) {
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


        // get the node
        return jnode;
    }
}
