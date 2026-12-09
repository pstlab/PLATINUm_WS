package it.cnr.istc.platinum.ws.app.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import org.springframework.mock.web.MockMultipartFile;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.nio.file.Files;
import java.nio.file.Path;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import it.cnr.istc.platinum.ws.app.service.middleware.mqtt.JsonMappingService;
import it.cnr.istc.platinum.ws.app.service.planning.ActingService;
import it.cnr.istc.platinum.ws.app.service.planning.PlanningService;
import it.cnr.istc.pst.platinum.control.acting.ActingAgentStatus;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlatinumWsAppRestControllerTest {
    private final PlanningService planning = mock(PlanningService.class);
    private final ActingService acting = mock(ActingService.class);
    private final ObjectMapper objectMapper = new ObjectMapper();
    private MockMvc mvc;
    @TempDir Path working;

    @BeforeEach
    void setup() {
        JsonMappingService mapper = new JsonMappingService();
        ReflectionTestUtils.setField(mapper, "mapper", objectMapper);
        PlatinumWsAppRestController controller = new PlatinumWsAppRestController();
        ReflectionTestUtils.setField(controller, "mapper", mapper);
        ReflectionTestUtils.setField(controller, "planning", planning);
        ReflectionTestUtils.setField(controller, "acting", acting);
        when(planning.getPlannerWorkingFolder()).thenReturn(working.toString());
        mvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void writesAndSelectsJsonPlanningInputs() throws Exception {
        for (String field : new String[] {"model", "problem"}) {
            String endpoint = field.equals("model") ? "domain" : "problem";
            String content = "description\nwith \"quotes\"";
            mvc.perform(post("/api/plan/" + endpoint + "/write")
                    .contentType("application/json")
                    .content(objectMapper.createObjectNode().put(field, content).toString()))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ok"));
            Path file = working.resolve(field.equals("model") ? "domain.ddl" : "problem.pdl");
            assertEquals(content, Files.readString(file));
            if (field.equals("model")) {
                verify(planning).setDomainDescriptionFile(file.toString());
            } else {
                verify(planning).setProblemDescriptionFile(file.toString());
            }
        }
    }

    @Test
    void rejectsMalformedOrInvalidJson() throws Exception {
        for (String body : new String[] {"{", "null", "[]", "{}", "{\"model\":42}"}) {
            mvc.perform(post("/api/plan/domain/write").contentType("application/json").content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentTypeCompatibleWith("application/json"))
                    .andExpect(jsonPath("$.status").value("error"));
        }
        verifyNoInteractions(planning);
    }

    @Test
    void requiresConfiguredPlanner() throws Exception {
        mvc.perform(post("/api/plan/synthesis"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.status").value("error"));
        verify(planning, never()).synthesis();
    }

    @Test
    void validatesGoalBeforeDispatch() throws Exception {
        String token = "{\"component\":\"robot\",\"predicate\":\"move\",\"start\":[1]}";
        mvc.perform(post("/api/act/goal").contentType("application/json")
                .content("{\"goals\":[" + token + "]}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value("error"));
        verifyNoInteractions(acting);
    }

    @Test
    void dispatchesOnlyWhenAgentReady() throws Exception {
        String body = "{\"goals\":[{\"component\":\"robot\",\"predicate\":\"move\"}]}";
        when(acting.getStatus()).thenReturn(ActingAgentStatus.OFFLINE);
        mvc.perform(post("/api/act/goal").contentType("application/json").content(body))
                .andExpect(status().isConflict());
        verify(acting, never()).buffer(any());
        when(acting.getStatus()).thenReturn(ActingAgentStatus.READY);
        mvc.perform(post("/api/act/goal").contentType("application/json").content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("READY"));
        verify(acting).buffer(objectMapper.readTree(body));
    }
    @Test
    void uploadsAndSelectsPlanningFiles() throws Exception {
        when(planning.isReady()).thenReturn(true);
        for (boolean domain : new boolean[] {true, false}) {
            String filename = domain ? "domain.ddl" : "problem.pdl";
            String part = domain ? "fileDdl" : "filePdl";
            String endpoint = domain ? "domain" : "problem";
            mvc.perform(multipart("/api/plan/" + endpoint + "/upload")
                    .file(new MockMultipartFile(part, "../../untrusted.txt", "text/plain",
                            "source".getBytes(java.nio.charset.StandardCharsets.UTF_8))))
                    .andExpect(status().isOk())
                    .andExpect(content().contentTypeCompatibleWith("application/json"))
                    .andExpect(jsonPath("$.status").value("ok"))
                    .andExpect(jsonPath("$.filename").value(filename))
                    .andExpect(jsonPath("$.plannerReady").value(true));
            assertEquals("source", Files.readString(working.resolve(filename)));
            if (domain) {
                verify(planning).setDomainDescriptionFile(working.resolve(filename).toString());
            } else {
                verify(planning).setProblemDescriptionFile(working.resolve(filename).toString());
            }
        }
    }

    @Test
    void rejectsMissingEmptyAndWrongContentTypeUploads() throws Exception {
        for (boolean domain : new boolean[] {true, false}) {
            String url = "/api/plan/" + (domain ? "domain" : "problem") + "/upload";
            String part = domain ? "fileDdl" : "filePdl";
            mvc.perform(multipart(url))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value("error"));
            mvc.perform(multipart(url).file(new MockMultipartFile(part, new byte[0])))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value("error"));
            mvc.perform(post(url).contentType("application/json").content("{}"))
                    .andExpect(status().isUnsupportedMediaType())
                    .andExpect(jsonPath("$.status").value("error"));
        }
        verifyNoInteractions(planning);
    }

    @Test
    void uploadStorageFailureReturnsJsonWithoutSelectingInput() throws Exception {
        Path notDirectory = Files.createFile(working.resolve("not-a-directory"));
        when(planning.getPlannerWorkingFolder()).thenReturn(notDirectory.toString());
        for (boolean domain : new boolean[] {true, false}) {
            mvc.perform(multipart("/api/plan/" + (domain ? "domain" : "problem") + "/upload")
                    .file(new MockMultipartFile(domain ? "fileDdl" : "filePdl", new byte[] {1})))
                    .andExpect(status().isInternalServerError())
                    .andExpect(jsonPath("$.status").value("error"));
        }
        verify(planning, never()).setDomainDescriptionFile(any());
        verify(planning, never()).setProblemDescriptionFile(any());
    }

}
