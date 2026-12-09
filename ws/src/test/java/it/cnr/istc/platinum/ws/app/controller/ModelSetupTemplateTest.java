package it.cnr.istc.platinum.ws.app.controller;

import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;
import org.thymeleaf.context.Context;
import org.thymeleaf.context.IExpressionContext;
import org.thymeleaf.linkbuilder.StandardLinkBuilder;
import nz.net.ultraq.thymeleaf.layoutdialect.LayoutDialect;
import java.util.Map;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ModelSetupTemplateTest {
    private SpringTemplateEngine engine() {
        var engine = new SpringTemplateEngine();
        var resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/"); resolver.setSuffix(".html"); resolver.setTemplateMode("HTML");
        engine.setTemplateResolver(resolver); engine.addDialect(new LayoutDialect());
        engine.setLinkBuilder(new StandardLinkBuilder() {
            protected String computeContextPath(IExpressionContext context, String base, Map<String,Object> parameters) { return "/test"; }
        });
        return engine;
    }
    @Test void combinesEditorsUploadsScenariosAndNavigation() {
        var context = new Context(); context.setVariable("page", "configure");
        context.setVariable("scenarios", List.of(Map.of("label", "Demo", "description", "Example scenario")));
        String html = engine().process("configure", context);
        for (String id : List.of("editorDdl", "editorPdl", "uploadDdl", "uploadPdl", "scenarioSelect")) {
            assertEquals(1, html.split("id=\"" + id + "\"", -1).length - 1, id);
        }
        assertTrue(html.contains("data-url=\"/test/api/plan/domain/write\""));
        assertTrue(html.contains("action=\"/test/planning/upload/pdl\""));
        assertTrue(html.contains("action=\"/test/configure/select\""));
        assertTrue(html.contains("Example scenario"));
        assertTrue(html.contains("Use DDL for planning"));
        assertFalse(html.contains("href=\"/test/write\""));
        assertFalse(html.contains("th:inline"));
    }
    @Test void redirectsOldWriteUrlToCombinedEditor() {
        assertEquals("redirect:/configure#model-editor", new PlatinumWsAppViewController().showWritePage(new ExtendedModelMap()));
    }
    @Test void actingConfigurationFollowsGoalInsideLeftColumn() {
        var context = new Context(); context.setVariable("page", "acting"); context.setVariable("status", "READY");
        String html = engine().process("acting", context);
        int goal = html.indexOf("id=\"jsoneditor\"");
        int uploads = html.indexOf("id=\"uploadPlatformMapping\"");
        int right = html.indexOf("aria-label=\"Acting monitoring\"");
        assertTrue(goal > 0 && uploads > goal && right > uploads);
        assertTrue(html.indexOf("</section>", goal) > uploads);
    }
    @Test void homeLinksToCombinedPage() {
        var context = new Context(); context.setVariable("page", "home");
        String html = engine().process("home", context);
        assertTrue(html.contains("href=\"/test/configure#model-editor\""));
        assertFalse(html.contains("Open Write"));
    }
}
