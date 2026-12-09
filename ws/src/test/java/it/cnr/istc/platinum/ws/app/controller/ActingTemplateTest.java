package it.cnr.istc.platinum.ws.app.controller;
import org.junit.jupiter.api.Test;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;
import org.thymeleaf.context.Context;
import org.thymeleaf.context.IExpressionContext;
import org.thymeleaf.linkbuilder.StandardLinkBuilder;
import nz.net.ultraq.thymeleaf.layoutdialect.LayoutDialect;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
class ActingTemplateTest {
    @Test void rendersDecoratedActingPageWithContextRelativeEndpoints() {
        var engine = new SpringTemplateEngine();
        var resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/"); resolver.setSuffix(".html"); resolver.setTemplateMode("HTML");
        engine.setTemplateResolver(resolver); engine.addDialect(new LayoutDialect());
        engine.setLinkBuilder(new StandardLinkBuilder() {
            protected String computeContextPath(IExpressionContext context, String base, Map<String,Object> parameters) { return "/test"; }
        });
        var context = new Context(); context.setVariable("page", "acting"); context.setVariable("status", "READY");
        String html = engine.process("acting", context);
        assertTrue(html.contains("data-feedback-url=\"/test/api/act/monitor/feedback\""));
        assertTrue(html.contains("src=\"/test/js/acting-monitor.js\""));
        assertTrue(html.contains("id=\"jsoneditor\""));
        assertTrue(html.contains("id=\"dispatch-messages\""));
        assertTrue(html.contains("id=\"feedback-messages\""));
assertFalse(html.contains("th:inline"));
assertTrue(html.indexOf("id=\"current-goal-status\"") < html.indexOf("action=\"/test/acting/setup\""));
assertTrue(html.contains("class=\"message-columns\""));
assertTrue(html.contains("class=\"feedback-column\""));
assertTrue(html.indexOf("id=\"manual-heading\"") < html.indexOf("id=\"feedback-messages\""));
assertTrue(html.contains("id=\"execution-plan\""));
assertTrue(html.contains("href=\"/test/css/acting-monitor.css\""));

    }
}
