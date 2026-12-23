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
    @Test void actingConfigurationPrecedesGoalInsideLeftColumn() {
        var context = new Context(); context.setVariable("page", "acting"); context.setVariable("status", "READY");
        String html = engine().process("acting", context);
        int goal = html.indexOf("id=\"jsoneditor\"");
        int uploads = html.indexOf("id=\"uploadPlatformMapping\"");
        int right = html.indexOf("aria-label=\"Acting monitoring\"");
        assertTrue(uploads > 0 && goal > uploads && right > goal);
        assertTrue(html.indexOf("</details>", uploads) < goal);
    }
@Test void sharedNotificationsRenderAboveWorkspaceAndEscapeMessages() {
    for (String page : List.of("configure", "plan", "acting")) {
        var context = new Context(); context.setVariable("page", page);
        context.setVariable("scenarios", List.of());
        context.setVariable("plannerReady", false);
        for (String key : List.of("message", "mReady", "mError", "mWarn")) context.setVariable(key, "<unsafe>" + key);
        String html = engine().process(page, context);
        assertEquals(4, html.split("data-app-dismiss=\"alert\"", -1).length - 1);
        assertFalse(html.contains("<unsafe>"));
        assertTrue(html.contains("&lt;unsafe&gt;"));
        assertTrue(html.contains("src=\"/test/js/application.js\""));
        assertTrue(html.contains("aria-current=\"page\""));
        if (page.equals("configure")) assertTrue(html.indexOf("page-notifications") < html.indexOf("model-setup-columns"));
        if (page.equals("plan")) assertTrue(html.indexOf("page-notifications") < html.indexOf("planning-columns"));
    }
}
@Test void homeLinksToCombinedPage()
 {
        var context = new Context(); context.setVariable("page", "home");
        String html = engine().process("home", context);
        assertTrue(html.contains("href=\"/test/configure#model-editor\""));
        assertFalse(html.contains("Open Write"));
    }
    @Test void analyticsRendersContextRelativeLinks() {
        var context = new Context(); context.setVariable("page", "analytics");
        String html = engine().process("analytics", context);
        assertTrue(html.contains("data-api=\"/test/api/analytics\""));
        assertTrue(html.contains("src=\"/test/js/analytics.js\""));
    }
    @Test void planningEditorSubmitsEditedProblemAndKeepsSourceVisible() throws Exception {
        var controller = new PlatinumWsAppViewController();
        var planning = org.mockito.Mockito.mock(it.cnr.istc.platinum.ws.app.service.planning.PlanningService.class);
        org.springframework.test.util.ReflectionTestUtils.setField(controller, "planning", planning);
        var redirects = new org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap();
        assertEquals("redirect:/plan", controller.synthesis("edited problem", redirects));
        org.mockito.Mockito.verify(planning).synthesis("edited problem");
        assertEquals("edited problem", redirects.getFlashAttributes().get("editedPdl"));

        var context = new Context();
        context.setVariable("plannerReady", true);
        context.setVariable("selectedDdl", "<domain>");
        context.setVariable("editedPdl", "edited problem");
        String html = engine().process("plan", context);
        assertTrue(html.contains("name=\"editedPdl\""));
        assertTrue(html.contains("&lt;domain&gt;"));
        assertTrue(html.indexOf("id=\"planned-timelines-heading\"") < html.indexOf("id=\"plan-json-heading\""));
    }
}
