package com.app;

import com.app.document.dto.DocumentGenerateLatexRequest;
import com.app.document.dto.DocumentValidateRequest;
import com.app.document.model.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(username = "test-user")
class DocumentValidationAndGenerationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void testValidateValidDocument() throws Exception {
        CanonicalDocument doc = new CanonicalDocument();
        doc.setId("val-doc-1");
        doc.setTitle("Valid Document");
        doc.setBlocks(List.of(
            DocumentBlock.heading("h1", 1, List.of(InlineSpan.of("Heading 1"))),
            DocumentBlock.paragraph("p1", "left", List.of(InlineSpan.of("Sample text.")))
        ));

        DocumentValidateRequest request = new DocumentValidateRequest(doc);

        mockMvc.perform(post("/api/documents/validate")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.errors").isEmpty());
    }

    @Test
    void testValidateInvalidDocumentMissingTitle() throws Exception {
        CanonicalDocument doc = new CanonicalDocument();
        doc.setId("val-doc-2");
        doc.setTitle(""); // Invalid empty title
        doc.setBlocks(List.of());

        DocumentValidateRequest request = new DocumentValidateRequest(doc);

        mockMvc.perform(post("/api/documents/validate")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.errors").isArray());
    }

    @Test
    void testGenerateLatexFromArbitraryDocument() throws Exception {
        CanonicalDocument doc = new CanonicalDocument();
        doc.setId("gen-doc-1");
        doc.setTitle("Aayush Resume");
        doc.setBlocks(List.of(
            DocumentBlock.heading("h1", 1, List.of(InlineSpan.of("Aayush Srivastava"))),
            DocumentBlock.heading("h2", 2, List.of(InlineSpan.of("Education"))),
            DocumentBlock.paragraph("p1", "left", List.of(
                InlineSpan.of("Amity University", List.of(TextMark.of("bold")))
            )),
            DocumentBlock.bulletList("bl1", List.of(
                new ListItem("li1", List.of(InlineSpan.of("Java"))),
                new ListItem("li2", List.of(InlineSpan.of("Spring Boot")))
            ))
        ));

        DocumentGenerateLatexRequest request = new DocumentGenerateLatexRequest(doc);

        mockMvc.perform(post("/api/documents/generate-latex")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.latexSource").isString())
                .andExpect(jsonPath("$.latexSource").value(org.hamcrest.Matchers.containsString("\\section{Aayush Srivastava}")))
                .andExpect(jsonPath("$.latexSource").value(org.hamcrest.Matchers.containsString("\\subsection{Education}")))
                .andExpect(jsonPath("$.latexSource").value(org.hamcrest.Matchers.containsString("\\textbf{Amity University}")))
                .andExpect(jsonPath("$.latexSource").value(org.hamcrest.Matchers.containsString("\\begin{itemize}")))
                .andExpect(jsonPath("$.latexSource").value(org.hamcrest.Matchers.containsString("\\item Java")));
    }
}
