package it.cnr.istc.platinum.ws.app.service.planning;

import it.cnr.istc.pst.platinum.ai.deliberative.solver.*;
import it.cnr.istc.pst.platinum.ai.framework.microkernel.lang.ex.NoSolutionFoundException;
import it.cnr.istc.platinum.ws.app.service.analytics.ReportData;
import org.bson.Document;

public class MeasuredSolver extends PseudoControllabilityAwareSolver {
    private static final ThreadLocal<Document> LAST = new ThreadLocal<>();
    protected MeasuredSolver(long timeout) { super(timeout); }
    static void reset() { LAST.remove(); }
    static Document take() {
        Document result = LAST.get();
        LAST.remove();
        return result == null ? new Document("solvingSteps", null) : result;
    }
    @Override public SearchSpaceNode solve() throws NoSolutionFoundException {
        long start = System.nanoTime();
        try { return super.solve(); }
        finally { LAST.set(new Document("solvingSteps", stepCounter).append("solverWallTimeMs", ReportData.elapsed(start))
            .append("solverTimeoutMs", timeout)); }
    }
}
