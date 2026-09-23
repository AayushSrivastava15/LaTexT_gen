package com.app.latex.controller;

import com.app.document.model.CanonicalDocument;
import com.app.document.service.DocumentService;
import com.app.latex.dto.CompilationStatusResponse;
import com.app.latex.dto.CompilationTriggerRequest;
import com.app.latex.generator.LatexGenerator;
import com.app.latex.service.CompilationJob;
import com.app.latex.service.CompilationJobService;
import com.app.latex.service.CompilationStatus;
import com.app.storage.FileStorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.InputStream;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class CompilationController {

    private static final Logger log = LoggerFactory.getLogger(CompilationController.class);

    private final CompilationJobService compilationJobService;
    private final DocumentService documentService;
    private final LatexGenerator latexGenerator;
    private final FileStorageService fileStorageService;

    public CompilationController(
            CompilationJobService compilationJobService,
            DocumentService documentService,
            LatexGenerator latexGenerator,
            FileStorageService fileStorageService
    ) {
        this.compilationJobService = compilationJobService;
        this.documentService = documentService;
        this.latexGenerator = latexGenerator;
        this.fileStorageService = fileStorageService;
    }

    /**
     * Trigger compilation for a document:
     * POST /api/documents/{documentId}/compile
     */
    @PostMapping("/documents/{documentId}/compile")
    public ResponseEntity<Map<String, Object>> compileDocument(
            @PathVariable String documentId,
            @RequestBody(required = false) CompilationTriggerRequest request
    ) {
        String source = null;
        Long version = 1L;

        if (request != null && request.source() != null && !request.source().isBlank()) {
            source = request.source();
            version = request.version() != null ? request.version() : 1L;
        } else {
            CanonicalDocument doc = documentService.getDocumentById(documentId);
            if (doc != null) {
                source = latexGenerator.generate(doc).latexSource();
                version = doc.getVersion() != null ? doc.getVersion() : 1L;
            }
        }

        if (source == null || source.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "Document source cannot be empty for compilation",
                    "status", "FAILED"
            ));
        }

        String compiler = request != null ? request.compiler() : "XELATEX";
        CompilationJob job = compilationJobService.submitJob(documentId, version, source, compiler);

        return ResponseEntity.ok(Map.of(
                "jobId", job.getJobId(),
                "status", job.getStatus().name(),
                "documentVersion", job.getDocumentVersion()
        ));
    }

    /**
     * Poll compilation job status:
     * GET /api/compilations/{jobId}
     */
    @GetMapping("/compilations/{jobId}")
    public ResponseEntity<CompilationStatusResponse> getCompilationStatus(@PathVariable String jobId) {
        CompilationJob job = compilationJobService.getJob(jobId);
        if (job == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(CompilationStatusResponse.fromJob(job));
    }

    /**
     * Cancel an in-progress compilation:
     * POST /api/compilations/{jobId}/cancel
     */
    @PostMapping("/compilations/{jobId}/cancel")
    public ResponseEntity<Map<String, Object>> cancelCompilation(@PathVariable String jobId) {
        boolean cancelled = compilationJobService.cancelJob(jobId);
        if (!cancelled) {
            CompilationJob job = compilationJobService.getJob(jobId);
            if (job == null) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(Map.of(
                    "jobId", jobId,
                    "status", job.getStatus().name(),
                    "message", "Job already completed or terminated"
            ));
        }
        return ResponseEntity.ok(Map.of(
                "jobId", jobId,
                "status", "CANCELLED",
                "message", "Compilation job successfully cancelled"
        ));
    }

    /**
     * Secure access endpoint streaming the compiled PDF:
     * GET /api/documents/{documentId}/pdf
     */
    @GetMapping("/documents/{documentId}/pdf")
    public ResponseEntity<byte[]> getCompiledPdf(@PathVariable String documentId) {
        CompilationJob latestJob = compilationJobService.getLatestJobForDocument(documentId);
        if (latestJob == null || latestJob.getStatus() != CompilationStatus.COMPLETED || latestJob.getPdfStoragePath() == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }

        byte[] pdfBytes = fileStorageService.downloadFile(latestJob.getPdfStoragePath());
        if (pdfBytes == null || pdfBytes.length == 0) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }

        String title = "document";
        try {
            CanonicalDocument doc = documentService.getDocumentById(documentId);
            if (doc != null && doc.getTitle() != null && !doc.getTitle().isBlank()) {
                title = doc.getTitle();
            }
        } catch (Exception ignored) {}

        String sanitizedFilename = title.replaceAll("[^a-zA-Z0-9.-]", "_") + ".pdf";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + sanitizedFilename + "\"");
        headers.setContentLength(pdfBytes.length);

        return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
    }
}
