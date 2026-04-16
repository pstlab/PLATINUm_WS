package it.cnr.istc.platinum.ws.triffid.strategy;

import java.util.ArrayList;
import java.util.List;

import it.cnr.istc.pst.platinum.ai.deliberative.solver.SearchSpaceNode;
import it.cnr.istc.pst.platinum.ai.deliberative.strategy.SearchStrategy;

/**
 * Search strategy for optimizing the makespan of the generated plans. The strategy compares the nodes in the search space based on their estimated makespan, and in case of ties, it considers the heuristic cost of the nodes. The strategy also provides a method for pruning the search space based on a specified threshold for a domain-specific metric.
 */
public class MakespanOptimizationSearchStrategy extends SearchStrategy {

    /**
	 * 
	 */
	protected MakespanOptimizationSearchStrategy() {
		super("MakespanOptimizationSearchStrategy");
	}
	
	/**
	 * 
	 */
	@Override
	public void enqueue(SearchSpaceNode node) {

        // compute and set heuristic cost
        node.setHeuristicCost(this.computeHeuristicCost(node));
        // compute and set heuristic makespan
        node.setHeuristicMakespan(this.computeHeuristicMakespan(node));
		
        // enqueu the node 
        this.fringe.offer(node);
	}
	
	/**
	 * 
	 */
	@Override
	public int compare(SearchSpaceNode o1, SearchSpaceNode o2) {

        // compare makespan 
        double mk1 = o1.getPlanMakespan()[1] + o1.getPlanHeuristicMakespan()[1];
        double mk2 = o2.getPlanMakespan()[1] + o2.getPlanHeuristicMakespan()[1];

		// compare makespan
		return  mk1 < mk2 ? -1 : mk1 > mk2 ? 1 :
                // check heuristic cost
				o1.getPlanHeuristicCost()[0] < o2.getPlanHeuristicCost()[0] ? -1 : o1.getPlanHeuristicCost()[0] > o2.getPlanHeuristicCost()[0] ? 1 :
					0;
	}
	
	/**
	 * 
	 * @param threshold
	 */
	public void prune(double threshold) {
		
		// list of nodes to remove
		List<SearchSpaceNode> toRemove = new ArrayList<>();
		for (SearchSpaceNode node : this.fringe) {
			// check metric
			PathMetric metric = (PathMetric) node.getDomainSpecificMetric();
			if (metric.getCoverage() < threshold) {
				toRemove.add(node);
			}
		}
		
		// remove the nodes from the fringe
		for (SearchSpaceNode node : toRemove) {
			this.fringe.remove(node);
		}
	}

}
