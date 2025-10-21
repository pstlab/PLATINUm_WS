package it.cnr.istc.platinum.ws.triffid;

import org.jgrapht.traverse.DepthFirstIterator;

import it.cnr.istc.platinum.ws.triffid.solver.TriffidSolver;
import it.cnr.istc.platinum.ws.triffid.strategy.TriffidHeuristicSearchStrategy;
import it.cnr.istc.pst.platinum.ai.deliberative.Planner;
import it.cnr.istc.pst.platinum.ai.deliberative.heuristic.HierarchicalFlawSelectionHeuristic;
import it.cnr.istc.pst.platinum.ai.deliberative.heuristic.RandomFlawSelectionHeuristic;
import it.cnr.istc.pst.platinum.ai.deliberative.heuristic.ReverseHierarchicalFlawSelectionHeuristic;
import it.cnr.istc.pst.platinum.ai.deliberative.solver.PseudoControllabilityAwareSolver;
import it.cnr.istc.pst.platinum.ai.deliberative.strategy.DepthFirstSearchStrategy;
import it.cnr.istc.pst.platinum.ai.deliberative.strategy.GreedyDepthSearchStrategy;
import it.cnr.istc.pst.platinum.ai.deliberative.strategy.StandardDeviationMinimizationSearchStrategy;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.annotation.cfg.FrameworkLoggerConfiguration;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.annotation.cfg.deliberative.FlawSelectionHeuristicsConfiguration;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.annotation.cfg.deliberative.PlannerSolverConfiguration;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.annotation.cfg.deliberative.SearchStrategyConfiguration;
import it.cnr.istc.pst.platinum.ai.framework.utils.log.FrameworkLoggingLevel;


/**
 * 
 */
@PlannerSolverConfiguration(

    // set custom solver 
    //solver = TriffidSolver.class,
    solver = PseudoControllabilityAwareSolver.class,
    // set timeout to 1 minute
    timeout = 60000
)
@FlawSelectionHeuristicsConfiguration(
    //heuristics = RandomFlawSelectionHeuristic.class
    //heuristics = ReverseHierarchicalFlawSelectionHeuristic.class
    heuristics = HierarchicalFlawSelectionHeuristic.class
)
@SearchStrategyConfiguration(
    //strategy = TriffidHeuristicSearchStrategy.class
    strategy = GreedyDepthSearchStrategy.class
    //strategy = StandardDeviationMinimizationSearchStrategy.class
    //strategy = DepthFirstSearchStrategy.class
)
@FrameworkLoggerConfiguration(
    level = FrameworkLoggingLevel.INFO
)
public class TriffidPlanner extends Planner {

    protected TriffidPlanner() {
        super();
    }
}
