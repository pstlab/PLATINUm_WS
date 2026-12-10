package it.cnr.istc.platinum.ws.app.service.analytics;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.bson.Document;
import java.io.IOException;
import java.util.Date;

@Component
public class AnalyticsRequestFilter extends OncePerRequestFilter {
    private final Analytics analytics;
    public AnalyticsRequestFilter(Analytics analytics) { this.analytics = analytics; }

    @Override protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if ("GET".equals(request.getMethod()) && !path.endsWith("/synthesis")) return true;
        return !(path.startsWith("/api/plan/") || path.startsWith("/api/act/") || path.startsWith("/acting/")
            || path.startsWith("/planning/") || path.equals("/configure/select") || path.equals("/plan/synthesis") || path.equals("/mixed/revise"));
    }

    @Override protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        var metadata = new Document("method", request.getMethod()).append("path", request.getRequestURI());
        String id = analytics.begin("requests", metadata);
        Analytics.REQUEST.set(id);
        response.setHeader("X-Analytics-Request-Id", id);
        long start = System.nanoTime();
        Exception failure = null;
        try { chain.doFilter(request, response); }
        catch (IOException | ServletException | RuntimeException e) { failure = e; throw e; }
        finally {
            Analytics.REQUEST.remove();
            int status = failure == null ? response.getStatus() : 500;
            analytics.record("requests", id, "HTTP_ENDED", new Document("error", failure == null ? null : failure.toString()),
                metadata.append("httpStatus", status).append("status", status < 400 ? "COMPLETED" : "FAILED")
                    .append("durationMs", ReportData.elapsed(start)).append("endedAt", new Date()));
        }
    }
}
