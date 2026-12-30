package com.app;

import com.app.latex.service.CompilationJob;
import com.app.latex.service.CompilationJobService;
import com.app.latex.service.CompilationStatus;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "app.latex.mode=mock")
@AutoConfigureMockMvc
class CompilationJobAndControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CompilationJobService jobService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @WithMockUser(username = "test-user")
    void testEndToEndCompilationLifecycle() throws Exception {
        String compilePayload = """
                {
                    "compiler": "XELATEX",
                    "source": "\\\\documentclass{article}\\n\\\\begin{document}\\nHello Live PDF\\\\end{document}",
                    "version": 1
                }
                """;

        MvcResult submitResult = mockMvc.perform(post("/api/documents/doc-resume-01/compile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(compilePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobId").isString())
                .andExpect(jsonPath("$.status", org.hamcrest.Matchers.in(java.util.List.of("QUEUED", "PREPARING", "COMPILING"))))
                .andReturn();

        JsonNode submitNode = objectMapper.readTree(submitResult.getResponse().getContentAsString());
        String jobId = submitNode.get("jobId").asText();

        int attempts = 0;
        CompilationStatus finalStatus = null;
        while (attempts < 20) {
            Thread.sleep(100);
            MvcResult pollResult = mockMvc.perform(get("/api/compilations/" + jobId))
                    .andExpect(status().isOk())
                    .andReturn();

            JsonNode pollNode = objectMapper.readTree(pollResult.getResponse().getContentAsString());
            String status = pollNode.get("status").asText();
            if ("COMPLETED".equals(status) || "FAILED".equals(status)) {
                finalStatus = CompilationStatus.valueOf(status);
                break;
            }
            attempts++;
        }

        assertEquals(CompilationStatus.COMPLETED, finalStatus, "Compilation job must reach COMPLETED status");

        mockMvc.perform(get("/api/documents/doc-resume-01/pdf"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("inline; filename=")));
    }

    @Test
    @WithMockUser(username = "test-user")
    void testCompilationCancellation() throws Exception {
        CompilationJob job = jobService.submitJob("doc-cancel-test", "test-user", 1L, "\\simulate{cancellation}", "XELATEX");
        assertNotNull(job);

        mockMvc.perform(post("/api/compilations/" + job.getJobId() + "/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        assertEquals(CompilationStatus.CANCELLED, job.getStatus());
    }

    @Test
    void testVersionConsistencyAndRaceConditionHandling() {
        CompilationJob jobV10 = jobService.submitJob("doc-race-01", "test-user", 10L, "\\documentclass{article}\\begin{document}V10\\end{document}", "XELATEX");
        CompilationJob jobV11 = jobService.submitJob("doc-race-01", "test-user", 11L, "\\documentclass{article}\\begin{document}V11\\end{document}", "XELATEX");

        CompilationJob latest = jobService.getLatestJobForDocument("doc-race-01");
        assertNotNull(latest);
        assertEquals(jobV11.getJobId(), latest.getJobId());
        assertEquals(11L, latest.getDocumentVersion());
    }
}
