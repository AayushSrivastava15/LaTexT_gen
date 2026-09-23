package com.app;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class PdfConversionWorkflowTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private byte[] createTestPdf() throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (PDDocument doc = new PDDocument()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream stream = new PDPageContentStream(doc, page)) {
                stream.beginText();
                stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), 16);
                stream.newLineAtOffset(50, 720);
                stream.showText("Aayush Resume");
                stream.newLineAtOffset(0, -30);
                stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), 13);
                stream.showText("Experience");
                stream.newLineAtOffset(0, -20);
                stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 10);
                stream.showText("Lead Architect building Reverse Overleaf.");
                stream.endText();
            }
            doc.save(baos);
        }
        return baos.toByteArray();
    }

    @Test
    void testEndToEndUploadAndConversionFlow() throws Exception {
        byte[] pdfBytes = createTestPdf();
        MockMultipartFile file = new MockMultipartFile(
            "file", "my-resume.pdf", "application/pdf", pdfBytes
        );

        // 1. Upload PDF
        MvcResult uploadResult = mockMvc.perform(multipart("/api/uploads/pdf").file(file))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.uploadId").isString())
            .andExpect(jsonPath("$.status").value("UPLOADED"))
            .andReturn();

        JsonNode uploadJson = objectMapper.readTree(uploadResult.getResponse().getContentAsString());
        String uploadId = uploadJson.get("uploadId").asText();
        assertNotNull(uploadId);

        // 2. Verify Original PDF streaming endpoint
        mockMvc.perform(get("/api/uploads/" + uploadId + "/file"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_PDF));

        // 3. Create Conversion Job
        MvcResult convResult = mockMvc.perform(post("/api/conversions/pdf/" + uploadId))
            .andExpect(status().isAccepted())
            .andExpect(jsonPath("$.conversionId").isString())
            .andReturn();

        JsonNode convJson = objectMapper.readTree(convResult.getResponse().getContentAsString());
        String conversionId = convJson.get("conversionId").asText();
        assertNotNull(conversionId);

        // 4. Poll Conversion Status until COMPLETED
        String status = "PROCESSING";
        String documentId = null;
        for (int i = 0; i < 30; i++) {
            Thread.sleep(150);
            MvcResult statusResult = mockMvc.perform(get("/api/conversions/" + conversionId))
                .andExpect(status().isOk())
                .andReturn();

            JsonNode statusJson = objectMapper.readTree(statusResult.getResponse().getContentAsString());
            status = statusJson.get("status").asText();
            if ("COMPLETED".equals(status)) {
                documentId = statusJson.get("documentId").asText();
                assertTrue(statusJson.get("confidence").asDouble() > 0.5);
                break;
            } else if ("FAILED".equals(status)) {
                fail("Conversion failed: " + statusJson.get("message").asText());
            }
        }

        assertEquals("COMPLETED", status, "Conversion job should complete");
        assertNotNull(documentId);

        // 5. Fetch Reconstructed Canonical Document
        mockMvc.perform(get("/api/documents/" + documentId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.id").value(documentId))
            .andExpect(jsonPath("$.data.title").isString())
            .andExpect(jsonPath("$.data.blocks").isArray());
    }
}
