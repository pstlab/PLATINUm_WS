package it.cnr.istc.platinum.ws.app.service.middleware.mqtt;

import java.io.IOException;
import java.util.Map;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import it.cnr.istc.platinum.ws.app.service.mongo.GroundingRepositoryService;
import it.cnr.istc.platinum.ws.app.service.mongo.SymbolGrounding;
import it.cnr.istc.pst.platinum.ai.executive.pdb.ExecutionNode;
import it.cnr.istc.pst.platinum.ai.framework.domain.component.Token;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.ConstraintCategory;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.lang.plan.SolutionPlan;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.lang.plan.Timeline;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.lang.relations.Relation;
import it.cnr.istc.pst.platinum.control.lang.AgentTaskDescription;
import it.cnr.istc.pst.platinum.control.lang.PlatformCommand;
import it.cnr.istc.pst.platinum.control.lang.TokenDescription;

/**
 * Service for mapping JSON structures to Java objects and vice versa.
 */
@Service
public class JsonMappingService {

    private static final Logger log = LoggerFactory.getLogger(JsonMappingService.class);

    @Autowired
    private GroundingRepositoryService repository;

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
     * This method converts a solution plan into a JSON structure to be sent to the client.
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
                var predicate = tk.getPredicate();
                tknode.put("predicate", predicate.getValue().getLabel());
                ArrayNode parameters = tknode.putArray("parameters");
                for (var parameter : predicate.getParameters()) {
                    switch (parameter.getType()) {
                        case ENUMERATION_PARAMETER_TYPE -> {
                            var enumeration = (it.cnr.istc.pst.platinum.ai.framework.parameter.lang.EnumerationParameter) parameter;
                            parameters.add(String.join("_", enumeration.getValues()));
                        }
                        case NUMERIC_PARAMETER_TYPE -> {
                            var numeric = (it.cnr.istc.pst.platinum.ai.framework.parameter.lang.NumericParameter) parameter;
                            parameters.add(numeric.getLowerBound() == numeric.getUpperBound()
                                ? String.valueOf(numeric.getLowerBound())
                                : "[" + numeric.getLowerBound() + ".." + numeric.getUpperBound() + "]");
                        }
                    }
                }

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

    /**
     * 
     * @param cmd
     * @return
     */
    public JsonNode cmd2json(PlatformCommand cmd) {

        // prepare empty JSON node with an empty object
        ObjectNode jnode = this.mapper.createObjectNode();
        // create the root node of the json object
        jnode = this.mapper.createObjectNode();

        // convert command token to JSON structure
        JsonNode jToken = this.token2json(cmd.getNode());

        // set ID
        jnode.put("tokenId", cmd.getId());
        jnode.put("commandType", cmd.getCommandType());
        jnode.set("token", jToken);

        // add a description of next tokens to be dispatched
        ArrayNode next = this.mapper.createArrayNode();
        // check next token(s)
        ExecutionNode nNode = cmd.getNode().getNext();
        // iterate over the next 3 tokens to be dispatched 
        while (nNode != null && next.size() < 3) {

            // convert next command token to JSON structure
            JsonNode jNext = this.token2json(nNode);
            // add JSON to the next tokens
            next.add(jNext);
            // update next node
            nNode = nNode.getNext();
        }

        // set the computed list of next tokens to be dispatched
        jnode.set("next", next);
        // get the node
        return jnode;
    }


    /**
     * Method to convert a token description into a JSON structure to be sent to the client.
     * 
     * Eventually this mehtod can extend the JSON structure with additional application-level information about the token, e.g., the grounding of the token predicate.
     * 
     * @param node
     * @return
     */
    public JsonNode token2json(ExecutionNode node) {

        // prepare empty JSON node with an empty object
        ObjectNode jnode = this.mapper.createObjectNode();
        // create the root node of the json object
        jnode = this.mapper.createObjectNode();

        // set token data into the JSON structure
        jnode.put("id", node.getId());
        jnode.put("component", node.getComponent());

        // get the signature 
        String gSignature = node.getPredicate().getGroundSignature();
        // get pieces
        String[] splits = gSignature.split("-");

        // set predicate
        jnode.put("predicate", splits[0]);

        // set parameter mapping list
        ArrayNode paramMappings = this.mapper.createArrayNode();
        // set parameteres as list
        ArrayNode params = this.mapper.createArrayNode();

        // add parameters to the array
        for (int i = 1; i < splits.length; i++) {
            // get parameter
            String symbol = splits[1];
            // check if the symbol is a boolean 
            if (symbol.equalsIgnoreCase("true")) {
                // add boolean
                params.add(true);

            } else if (symbol.equalsIgnoreCase("false")) {
                // add boolean
                params.add(false);

            } else {
                // just add the symbol
                params.add(symbol);
            }

            // process the parameter to check if a symbol grounding can be extracted from the repository
            Optional<SymbolGrounding> grounding = this.repository.findBySymbol(symbol);



            // check if any grounding has been found for the symbol
            if (!grounding.isEmpty()) {

                // get the JSON description of the symbol
                String mappingString = grounding.get().toJsonString();
                try {
                    
                    // read the json string to extract the JSON object
                    JsonNode mappingNode = this.mapper.readTree(mappingString);
                    // add mapping node to the list
                    paramMappings.add(mappingNode);
                    log.debug("Symbol grounding found for \"{}\"", symbol);

                } catch (IOException e) {
                    // handle the exception
                    log.warn("Error while parsing the symbol grounding for \"{}\": {}", symbol, e.getMessage());
                }
            }
        }

        // set parameters
        jnode.set("parameters", params);
        jnode.set("mapping", paramMappings);

        // set start time interval
        ArrayNode start = this.mapper.createArrayNode();
        start.add(node.getStart()[0]);
        start.add(node.getStart()[1]);
        jnode.set("start", start);

        // set end time interval
        ArrayNode end = this.mapper.createArrayNode();
        end.add(node.getEnd()[0]);
        end.add(node.getEnd()[1]);
        jnode.set("end", end);

        // set duration interval
        ArrayNode dur = this.mapper.createArrayNode();
        dur.add(node.getDuration()[0]);
        dur.add(node.getDuration()[1]);
        jnode.set("duration", dur);

        // get the node
        return jnode;
    }

    /**
     * 
     * @param payload
     * @return
     * @throws IOException 
     * @throws JsonMappingException 
     */
    public JsonNode parse(String payload) throws JsonMappingException, IOException {
        // extract JSON object from the JSON-formatted String
        return this.mapper.readTree(payload);
    }

    /**
     * 
     * @param payload
     * @return
     */
    public JsonNode parse(Map<String, Object> payload) {
        // extract JSON object from the JSON-formatted String
        return this.mapper.valueToTree(payload);
    }

    /**
     * Method to convert a JSON structure describing an agent task into an AgentTaskDescription object.
     * 
     * @param taskId
     * @param json
     * @return
     */
    public AgentTaskDescription json2task(long taskId, JsonNode json) {

        // create task description object
        AgentTaskDescription task = new AgentTaskDescription(taskId);
        // chck if a list of facts has been specified
        JsonNode facts = json.path("facts");
        // check facts 
        if (!facts.isNull() && facts.isArray()) {
            // read single facts
            for (JsonNode fact : facts) {
                // parse fact token description from JSON node
                TokenDescription tk = this.json2token(fact);
                // add fact description to the task 
                task.addFactDescription(tk);
            }
        }

        // check if a list of goals has been specified
        JsonNode goals = json.path("goals");
        // check goals 
        if (!goals.isNull() && goals.isArray()) {
            // read single goals
            for (JsonNode goal : goals) {
                // parse goal token description from JSON node
                TokenDescription tk = this.json2token(goal);
                // add goal description to the task
                task.addGoalDescription(tk);
            }
        }

        // return the task description
        return task;
    }

    /**
     * Method to convert a JSON structure describing a token into a TokenDescription object.
     * 
     * @param jnode
     * @return
     */
    public TokenDescription json2token(JsonNode jnode) {

         // convert json object to token description
        String component = jnode.get("component").asText();
        String predicate = jnode.get("predicate").asText();
        // prepare string parameters
        String[] parameters = null;
        // check parameters
        JsonNode params = jnode.path("parameters");
        // check parametes if any
        if (!params.isNull() && params.isArray()) {
            // initialize parameters
            parameters = new String[params.size()];
            for (int i = 0; i < params.size(); i++) {
                // set parameter
                parameters[i] = params.get(i).asText();
            }
        }

        // preapre start interval
        long[] start = null;
        // check start time bounds
        JsonNode bound = jnode.path("start");
        if (!bound.isNull() && bound.isArray()) {
            // set start time bound
            start = new long[] {
                bound.get(0).asLong(),
                bound.get(1).asLong()
            };
        }

        // prepare end interval
        long[] end = null;
        // check end time bounds
        bound = jnode.path("end");
        if (!bound.isNull() && bound.isArray()) {
            // set start time bound
            end = new long[] {
                bound.get(0).asLong(),
                bound.get(1).asLong()
            };
        }

        // preapre duration interval
        long[] duration = null;
        // check end time bounds
        bound = jnode.path("duration");
        if (!bound.isNull() && bound.isArray()) {
            // set start time bound
            duration = new long[] {
                bound.get(0).asLong(),
                bound.get(1).asLong()
            };
        }

        // create fact token description
        return new TokenDescription(
            component, 
            predicate,
            parameters,
            start,
            end,
            duration);
    }
}
