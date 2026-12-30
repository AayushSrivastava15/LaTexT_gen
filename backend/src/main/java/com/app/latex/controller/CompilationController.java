package com.app.latex.controller;

import com.app.document.model.CanonicalDocument;
import com.app.document.service.DocumentService;
import com.app.exception.ResourceNotFoundException;
import com.app.latex.dto.CompilationStatusResponse;
import com.app.latex.dto.CompilationTriggerRequest;
import com.app.latex.generator.LatexGenerator;
import com.app.latex.service.CompilationJob;
import com.app.latex.service.CompilationJobService;
import com.app.latex.service.CompilationStatus;
import com.app.security.SecurityAuditService;
import com.app.security.SecurityUtils;
import com.app.storage.FileStorageService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api")
public class CompilationController {

    private final CompilationJobService compilationJobService;
    private final DocumentService documentService;
    private final LatexGenerator latexGenerator;
    private final FileStorageService fileStorageService;
    private final SecurityAuditService auditService;

    public CompilationController(
            CompilationJobService compilationJobService,
            DocumentService documentService,
            LatexGenerator latexGenerator,
            FileStorageService fileStorageService,
            SecurityAuditService auditService
    ) {
        this.compilationJobService = compilationJobService;
        this.documentService = documentService;
        this.latexGenerator = latexGenerator;
        this.fileStorageService = fileStorageService;
        this.auditService = auditService;
    }

    @PostMapping("/documents/{documentId}/compile")
    public ResponseEntity<Map<String, Object>> compileDocument(
            @PathVariable String documentId,
            @Valid @RequestBody(required = false) CompilationTriggerRequest request
    ) {
        String ownerId = SecurityUtils.getCurrentUserId();
        // Reject foreign-owned documents; allow inline compilation of unsaved drafts when source is supplied
        Optional<CanonicalDocument> docOpt = documentService.findOwnedOrThrowIfForeign(documentId);

        String source;
        Long version = 1L;
        if (request != null && request.source() != null && !request.source().isBlank()) {
            source = request.source();
            if (request.version() != null) {
                version = request.version();
            } else if (docOpt.isPresent() && docOpt.get().getVersion() != null) {
                version = docOpt.get().getVersion().longValue();
            }
        } else if (docOpt.isPresent()) {
            CanonicalDocument doc = docOpt.get();
            source = latexGenerator.generate(doc).latexSource();
            version = doc.getVersion() != null ? doc.getVersion().longValue() : 1L;
        } else {
            throw new ResourceNotFoundException("Document not found with ID: " + documentId);
        }

        if (source == null || source.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "Document source cannot be empty for compilation",
                    "status", "FAILED"
            ));
        }

        String compiler = request != null ? request.compiler() : "XELATEX";
        CompilationJob job = compilationJobService.submitJob(documentId, ownerId, version, source, compiler);
        auditService.logEvent(ownerId, "COMPILATION_SUBMIT", job.getJobId(), "QUEUED");

        return ResponseEntity.ok(Map.of(
                "jobId", job.getJobId(),
                "status", job.getStatus().name(),
                "documentVersion", job.getDocumentVersion()
        ));
    }

    @GetMapping("/compilations/{jobId}")
    public ResponseEntity<CompilationStatusResponse> getCompilationStatus(@PathVariable String jobId) {
        String ownerId = SecurityUtils.getCurrentUserId();
        CompilationJob job = compilationJobService.getJobForOwner(jobId, ownerId);
        if (job == null) {
            auditService.logEvent(ownerId, "COMPILATION_ACCESS_DENIED", jobId, "NOT_FOUND_OR_FORBIDDEN");
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(CompilationStatusResponse.fromJob(job));
    }

    @PostMapping("/compilations/{jobId}/cancel")
    public ResponseEntity<Map<String, Object>> cancelCompilation(@PathVariable String jobId) {
        String ownerId = SecurityUtils.getCurrentUserId();
        CompilationJob existing = compilationJobService.getJobForOwner(jobId, ownerId);
        if (existing == null) {
            auditService.logEvent(ownerId, "COMPILATION_CANCEL_DENIED", jobId, "NOT_FOUND_OR_FORBIDDEN");
            return ResponseEntity.notFound().build();
        }

        boolean cancelled = compilationJobService.cancelJobForOwner(jobId, ownerId);
        if (!cancelled) {
            return ResponseEntity.ok(Map.of(
                    "jobId", jobId,
                    "status", existing.getStatus().name(),
                    "message", "Job already completed or terminated"
            ));
        }
        auditService.logEvent(ownerId, "COMPILATION_CANCEL", jobId, "CANCELLED");
        return ResponseEntity.ok(Map.of(
                "jobId", jobId,
                "status", "CANCELLED",
                "message", "Compilation job successfully cancelled"
        ));
    }

    @GetMapping("/documents/{documentId}/pdf")
    public ResponseEntity<byte[]> getCompiledPdf(@PathVariable String documentId) {
        String ownerId = SecurityUtils.getCurrentUserId();
        // Reject foreign-owned documents while allowing owner to stream compiled unsaved drafts
        Optional<CanonicalDocument> docOpt = documentService.findOwnedOrThrowIfForeign(documentId);

        CompilationJob latestJob = compilationJobService.getLatestJobForDocument(documentId);
        if (latestJob == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
        if (!ownerId.equals(latestJob.getOwnerId())) {
            auditService.logEvent(ownerId, "COMPILED_PDF_DENIED", documentId, "FORBIDDEN");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
        if (latestJob.getStatus() != CompilationStatus.COMPLETED || latestJob.getPdfStoragePath() == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }

        byte[] pdfBytes = fileStorageService.downloadFile(latestJob.getPdfStoragePath());
        if (pdfBytes == null || pdfBytes.length == 0) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }

        String title = docOpt.map(CanonicalDocument::getTitle)
                .filter(t -> t != null && !t.isBlank())
                .orElse("document");
        String sanitizedFilename = title.replaceAll("[^a-zA-Z0-9._-]", "_") + ".pdf";
        if (sanitizedFilename.length() > 100) {
            sanitizedFilename = sanitizedFilename.substring(0, 96) + ".pdf";
        }

        auditService.logEvent(ownerId, "COMPILED_PDF_DOWNLOAD", documentId, "SUCCESS");

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + sanitizedFilename + "\"");
        headers.setContentLength(pdfBytes.length);

        return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
    }
}
