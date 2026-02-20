package it.cnr.istc.platinum.ws.app.service.planning;

import it.cnr.istc.pst.platinum.ai.deliberative.Planner;
import it.cnr.istc.pst.platinum.ai.deliberative.heuristic.HierarchicalFlawSelectionHeuristic;
import it.cnr.istc.pst.platinum.ai.deliberative.heuristic.ReverseHierarchicalFlawSelectionHeuristic;
import it.cnr.istc.pst.platinum.ai.deliberative.solver.PseudoControllabilityAwareSolver;
import it.cnr.istc.pst.platinum.ai.deliberative.strategy.DepthFirstSearchStrategy;
import it.cnr.istc.pst.platinum.ai.deliberative.strategy.GreedyDepthSearchStrategy;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.annotation.cfg.FrameworkLoggerConfiguration;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.annotation.cfg.deliberative.FlawSelectionHeuristicsConfiguration;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.annotation.cfg.deliberative.PlannerSolverConfiguration;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.annotation.cfg.deliberative.SearchStrategyConfiguration;
import it.cnr.istc.pst.platinum.ai.framework.utils.log.FrameworkLoggingLevel;

/**
 * 
 */
@PlannerSolverConfiguration(
		solver = PseudoControllabilityAwareSolver.class
)
@FlawSelectionHeuristicsConfiguration(
		//heuristics = HierarchicalFlawSelectionHeuristic.class
		heuristics = ReverseHierarchicalFlawSelectionHeuristic.class
)
@SearchStrategyConfiguration(
		//strategy = StandardDeviationMinimizationSearchStrategy.class
        //strategy = DepthFirstSearchStrategy.class
		//strategy = MakespanOptimization.class
		strategy = GreedyDepthSearchStrategy.class
)
@FrameworkLoggerConfiguration(		
		// set logging level
		level = FrameworkLoggingLevel.WARNING
)
public class ApplicationPlanner extends Planner {

    protected ApplicationPlanner() {
        super();
    }

}
