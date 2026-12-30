package com.app;

import com.app.security.PayloadEncryptionService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityAuditAndEncryptionTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void allProtectedEndpointsRejectUnauthenticatedRequests() throws Exception {
        mockMvc.perform(get("/api/documents")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/documents").contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/documents/doc-resume-01")).andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/documents/doc-resume-01").contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/documents/doc-resume-01")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/documents/generate-latex").contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/documents/doc-resume-01/generate-latex")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/documents/validate").contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/documents/doc-resume-01/export/docx")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/documents/doc-resume-01/compile")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/documents/doc-resume-01/pdf")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/compilations/cmp-1234")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/compilations/cmp-1234/cancel")).andExpect(status().isUnauthorized());
        mockMvc.perform(multipart("/api/uploads/pdf")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/uploads/upl-1234/file")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/conversions/pdf/upl-1234")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/conversions/conv-1234")).andExpect(status().isUnauthorized());
    }

    @Test
    void forgedBearerTokenReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/documents")
                        .header("Authorization", "Bearer invalid.forged.token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED"));
    }

    @Test
    void queryStringTokensAreRejected() throws Exception {
        mockMvc.perform(get("/api/documents").param("token", "fake-jwt"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED"));

        mockMvc.perform(get("/api/documents").param("idToken", "fake-jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void publicHealthEndpointIncludesSecurityHeadersWithoutVersionLeak() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.version").doesNotExist())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("Referrer-Policy", "strict-origin-when-cross-origin"))
                .andExpect(header().string("Content-Security-Policy", containsString("default-src 'none'")))
                .andExpect(header().string("Permissions-Policy", containsString("camera=()")));
    }

    @Test
    void maliciousTraceIdHeaderIsReplacedWithSafeUuid() throws Exception {
        // Non-CRLF invalid trace ID is sanitized by TraceIdFilter to a fresh UUID
        MvcResult result = mockMvc.perform(get("/api/health")
                        .header("X-Trace-Id", "bad$trace;id with spaces!"))
                .andExpect(status().isOk())
                .andReturn();

        String returnedTraceId = result.getResponse().getHeader("X-Trace-Id");
        assertNotNull(returnedTraceId);
        assertDoesNotThrow(() -> UUID.fromString(returnedTraceId));

        // CRLF injection attempt is rejected outright or sanitized (never echoed back)
        MvcResult crlfResult = mockMvc.perform(get("/api/health")
                        .header("X-Trace-Id", "bad\r\nInjected-Header: evil"))
                .andReturn();
        assertTrue(crlfResult.getResponse().getStatus() == 400 || crlfResult.getResponse().getStatus() == 200);
        assertNull(crlfResult.getResponse().getHeader("Injected-Header"));
    }

    @Test
    void crossUserIdorIsolationForDocumentsAndUploads() throws Exception {
        // User A creates a document
        MvcResult createResult = mockMvc.perform(post("/api/documents")
                        .with(user("user-alice"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Alice Secret Resume\",\"templateId\":\"resume\"}"))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode createdJson = objectMapper.readTree(createResult.getResponse().getContentAsString());
        String docId = createdJson.get("data").get("id").asText();

        // User B cannot read, update, delete, compile, or download User A's document
        mockMvc.perform(get("/api/documents/" + docId).with(user("user-bob")))
                .andExpect(status().isNotFound());
        mockMvc.perform(put("/api/documents/" + docId)
                        .with(user("user-bob"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Hacked\"}"))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/documents/" + docId).with(user("user-bob")))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/documents/" + docId + "/compile").with(user("user-bob")))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/documents/" + docId + "/pdf").with(user("user-bob")))
                .andExpect(status().isNotFound());

        // User A uploads a PDF
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (PDDocument pdf = new PDDocument()) {
            pdf.addPage(new PDPage());
            pdf.save(baos);
        }
        MockMultipartFile file = new MockMultipartFile(
                "file", "alice\r\n\"evil.pdf", "application/pdf", baos.toByteArray()
        );
        MvcResult uploadResult = mockMvc.perform(multipart("/api/uploads/pdf")
                        .file(file)
                        .with(user("user-alice")))
                .andExpect(status().isOk())
                .andReturn();
        String uploadId = objectMapper.readTree(uploadResult.getResponse().getContentAsString()).get("uploadId").asText();

        // User B cannot download or convert User A's uploaded PDF
        mockMvc.perform(get("/api/uploads/" + uploadId + "/file").with(user("user-bob")))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/conversions/pdf/" + uploadId).with(user("user-bob")))
                .andExpect(status().isNotFound());

        // User A's download header has sanitized filename (no CRLF/quotes injection)
        mockMvc.perform(get("/api/uploads/" + uploadId + "/file").with(user("user-alice")))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", not(containsString("\r"))))
                .andExpect(header().string("Content-Disposition", not(containsString("\n"))));
    }

    @Test
    void aes256GcmEncryptionRoundTripRandomIvAndTamperDetection() {
        byte[] rawKey = new byte[32];
        for (int i = 0; i < 32; i++) rawKey[i] = (byte) (i + 1);
        String b64Key = Base64.getEncoder().encodeToString(rawKey);

        PayloadEncryptionService svc = new PayloadEncryptionService(b64Key, true);
        String plaintext = "{\"secret\":\"Sensitive LaTeX Resume Content\"}";

        String enc1 = svc.encryptText(plaintext);
        String enc2 = svc.encryptText(plaintext);

        assertTrue(enc1.startsWith("v1:"));
        assertNotEquals(enc1, enc2, "Random IV must produce distinct ciphertexts");
        assertEquals(plaintext, svc.decryptText(enc1));
        assertEquals(plaintext, svc.decryptText(enc2));

        // Tampering with ciphertext must fail GCM authentication tag check
        byte[] rawCipher = Base64.getDecoder().decode(enc1.substring(3));
        rawCipher[rawCipher.length - 1] ^= 0x01;
        String tampered = "v1:" + Base64.getEncoder().encodeToString(rawCipher);
        assertThrows(SecurityException.class, () -> svc.decryptText(tampered));

        // Binary chunk round-trip & SHA-256 verification
        byte[] pdfChunk = "FAKE-PDF-BYTES-12345".getBytes(StandardCharsets.UTF_8);
        byte[] encChunk = svc.encryptBytes(pdfChunk);
        assertArrayEquals(pdfChunk, svc.decryptBytes(encChunk));
        assertEquals(64, svc.sha256Hex(pdfChunk).length());
    }

    @Test
    void unsavedDraftCanBeCompiledAndSavedByOwnerButIsolatedFromOthers() throws Exception {
        String draftId = "doc_unsaved_draft_1";
        String compilePayload = "{\"compiler\":\"XELATEX\",\"source\":\"\\\\documentclass{article}\\\\begin{document}Draft PDF\\\\end{document}\",\"version\":1}";

        // Alice compiles an unsaved draft with inline LaTeX source
        MvcResult submit = mockMvc.perform(post("/api/documents/" + draftId + "/compile")
                        .with(user("user-alice"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(compilePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobId").isString())
                .andReturn();
        String jobId = objectMapper.readTree(submit.getResponse().getContentAsString()).get("jobId").asText();

        // Wait for mock compilation to finish
        for (int i = 0; i < 30; i++) {
            MvcResult poll = mockMvc.perform(get("/api/compilations/" + jobId).with(user("user-alice")))
                    .andExpect(status().isOk())
                    .andReturn();
            if ("COMPLETED".equals(objectMapper.readTree(poll.getResponse().getContentAsString()).get("status").asText())) {
                break;
            }
            Thread.sleep(100);
        }

        // Alice can download her compiled draft PDF; Bob cannot
        mockMvc.perform(get("/api/documents/" + draftId + "/pdf").with(user("user-alice")))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));
        mockMvc.perform(get("/api/documents/" + draftId + "/pdf").with(user("user-bob")))
                .andExpect(status().isNotFound());

        // Alice can upsert-save the unsaved draft via PUT
        mockMvc.perform(put("/api/documents/" + draftId)
                        .with(user("user-alice"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Alice Saved Draft\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(draftId))
                .andExpect(jsonPath("$.data.title").value("Alice Saved Draft"));

        // Bob still cannot read, overwrite, or compile Alice's saved draft
        mockMvc.perform(get("/api/documents/" + draftId).with(user("user-bob")))
                .andExpect(status().isNotFound());
        mockMvc.perform(put("/api/documents/" + draftId)
                        .with(user("user-bob"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Bob Hijack\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void encryptionServiceFailsFastWithoutKeyWhenFirebaseEnabled() {
        assertThrows(IllegalStateException.class, () -> new PayloadEncryptionService("", true));
        assertThrows(IllegalStateException.class, () -> new PayloadEncryptionService("short", true));
    }
}
