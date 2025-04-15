package it.cnr.istc.platinum.ws.triffid;

import it.cnr.istc.platinum.ws.triffid.solver.TriffidSolver;
import it.cnr.istc.platinum.ws.triffid.strategy.TriffidHeuristicSearchStrategy;
import it.cnr.istc.pst.platinum.ai.deliberative.Planner;
import it.cnr.istc.pst.platinum.ai.deliberative.heuristic.RandomFlawSelectionHeuristic;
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
    solver = TriffidSolver.class,

    // set timeout to 3 minute
    timeout = 180000
)
@FlawSelectionHeuristicsConfiguration(
    heuristics = RandomFlawSelectionHeuristic.class
)
@SearchStrategyConfiguration(
    strategy = TriffidHeuristicSearchStrategy.class
)
@FrameworkLoggerConfiguration(
    level = FrameworkLoggingLevel.OFF
)
public class TriffidPlanner extends Planner {

    protected TriffidPlanner() {
        super();
    }
}
