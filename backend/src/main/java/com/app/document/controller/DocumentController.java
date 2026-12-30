package com.app.document.controller;

import com.app.document.dto.*;
import com.app.document.model.CanonicalDocument;
import com.app.document.service.DocumentService;
import com.app.document.validation.DocumentValidator;
import com.app.dto.ApiResponse;
import com.app.export.docx.DocxExportService;
import com.app.latex.service.LatexService;
import com.app.security.SecurityAuditService;
import com.app.security.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentService documentService;
    private final LatexService latexService;
    private final DocxExportService docxExportService;
    private final DocumentValidator documentValidator;
    private final SecurityAuditService auditService;

    public DocumentController(DocumentService documentService,
                              LatexService latexService,
                              DocxExportService docxExportService,
                              DocumentValidator documentValidator,
                              SecurityAuditService auditService) {
        this.documentService = documentService;
        this.latexService = latexService;
        this.docxExportService = docxExportService;
        this.documentValidator = documentValidator;
        this.auditService = auditService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<DocumentSummaryDto>>> getAllDocuments() {
        List<DocumentSummaryDto> docs = documentService.getAllDocuments();
        return ResponseEntity.ok(ApiResponse.ok(docs));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<CanonicalDocument>> createDocument(
            @Valid @RequestBody(required = false) DocumentCreateRequest request) {
        DocumentCreateRequest safeReq = request != null ? request : new DocumentCreateRequest(null, "blank", "article");
        CanonicalDocument created = documentService.createDocument(safeReq);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Document created", created));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<CanonicalDocument>> getDocumentById(@PathVariable String id) {
        CanonicalDocument doc = documentService.getDocumentById(id);
        return ResponseEntity.ok(ApiResponse.ok(doc));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<CanonicalDocument>> updateDocument(
            @PathVariable String id,
            @Valid @RequestBody DocumentUpdateRequest request) {
        CanonicalDocument updated = documentService.updateDocument(id, request);
        return ResponseEntity.ok(ApiResponse.ok("Document updated", updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDocument(@PathVariable String id) {
        documentService.deleteDocument(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/generate-latex")
    public ResponseEntity<Map<String, Object>> generateLatexFromModel(
            @Valid @RequestBody DocumentGenerateLatexRequest request) {
        CanonicalDocument doc = request != null ? request.document() : null;
        if (doc == null) {
            return ResponseEntity.badRequest().body(Map.of(
                "error", "Document payload is required",
                "warnings", List.of("Null document payload")
            ));
        }

        GenerateLatexResponse response = latexService.generateLatex(doc);

        return ResponseEntity.ok(Map.of(
            "latexSource", response.latexSource(),
            "warnings", response.warnings() != null ? response.warnings() : List.of(),
            "version", doc.getVersion() != null ? doc.getVersion() : 1,
            "generatedAt", Instant.now().toString()
        ));
    }

    @PostMapping("/{id}/generate-latex")
    public ResponseEntity<GenerateLatexResponse> generateLatexById(@PathVariable String id) {
        CanonicalDocument doc = documentService.getDocumentById(id);
        GenerateLatexResponse response = latexService.generateLatex(doc);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/validate")
    public ResponseEntity<DocumentValidateResponse> validateDocument(
            @Valid @RequestBody DocumentValidateRequest request) {
        CanonicalDocument doc = request != null ? request.document() : null;
        DocumentValidateResponse response = documentValidator.validate(doc);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/export/docx")
    public ResponseEntity<byte[]> exportDocx(@PathVariable String id) {
        CanonicalDocument doc = documentService.getDocumentById(id);
        byte[] docxBytes = docxExportService.exportToDocx(doc);

        String rawTitle = doc.getTitle() != null && !doc.getTitle().isBlank() ? doc.getTitle() : "document";
        String safeFilename = rawTitle.replaceAll("[^a-zA-Z0-9._-]", "_") + ".docx";
        if (safeFilename.length() > 100) {
            safeFilename = safeFilename.substring(0, 95) + ".docx";
        }

        auditService.logEvent(SecurityUtils.getCurrentUserId(), "DOCUMENT_EXPORT_DOCX", id, "SUCCESS");

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headers.setContentDispositionFormData("attachment", safeFilename);

        return new ResponseEntity<>(docxBytes, headers, HttpStatus.OK);
    }
}
