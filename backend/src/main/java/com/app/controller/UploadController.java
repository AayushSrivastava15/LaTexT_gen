package com.app.controller;

import com.app.pdf.validation.PdfValidationService;
import com.app.security.SecurityAuditService;
import com.app.security.SecurityUtils;
import com.app.storage.FileStorageService;
import com.app.storage.UploadRegistry;
import com.app.storage.model.UploadRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/uploads")
public class UploadController {

    private static final Logger log = LoggerFactory.getLogger(UploadController.class);

    private final FileStorageService fileStorageService;
    private final PdfValidationService validationService;
    private final UploadRegistry uploadRegistry;
    private final SecurityAuditService auditService;

    public UploadController(
            FileStorageService fileStorageService,
            PdfValidationService validationService,
            UploadRegistry uploadRegistry,
            SecurityAuditService auditService
    ) {
        this.fileStorageService = fileStorageService;
        this.validationService = validationService;
        this.uploadRegistry = uploadRegistry;
        this.auditService = auditService;
    }

    @PostMapping(value = "/pdf", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> uploadPdf(@RequestParam("file") MultipartFile file) {
        String ownerId = SecurityUtils.getCurrentUserId();

        if (file == null || file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of(
                "status", "FAILED",
                "errorCode", "PDF_EMPTY",
                "message", "Uploaded PDF file cannot be empty."
            ));
        }

        String rawOriginalFilename = file.getOriginalFilename() != null ? file.getOriginalFilename() : "document.pdf";
        String originalFilename = sanitizeFilename(rawOriginalFilename);

        try {
            byte[] fileBytes = file.getBytes();

            // Perform upfront validation (magic bytes, MIME, page limit, size limit)
            validationService.validate(fileBytes, originalFilename);

            // Generate UUID-based internal storage path (untrusted input protection)
            String uploadId = "upl-" + UUID.randomUUID().toString().substring(0, 8);
            String storageName = UUID.randomUUID().toString() + ".pdf";
            String storagePath = String.format("uploads/%s/%s", uploadId, storageName);

            fileStorageService.uploadFile(
                storagePath,
                "application/pdf",
                new ByteArrayInputStream(fileBytes),
                fileBytes.length
            );

            UploadRecord record = new UploadRecord(
                uploadId,
                ownerId,
                originalFilename,
                storagePath,
                fileBytes.length,
                "application/pdf",
                Instant.now()
            );
            uploadRegistry.register(record);

            auditService.logEvent(ownerId, "PDF_UPLOAD", uploadId, "SUCCESS");
            log.info("PDF uploaded successfully: {} [uploadId: {}, size: {} bytes]", originalFilename, uploadId, fileBytes.length);

            return ResponseEntity.ok(Map.of(
                "uploadId", uploadId,
                "fileName", originalFilename,
                "size", fileBytes.length,
                "status", "UPLOADED"
            ));

        } catch (com.app.pdf.exception.PdfValidationException e) {
            auditService.logEvent(ownerId, "PDF_UPLOAD_REJECTED", originalFilename, e.getErrorCode());
            log.warn("Upload rejected for {}: [{}] {}", originalFilename, e.getErrorCode(), e.getMessage());
            return ResponseEntity.badRequest().body(Map.of(
                "status", "FAILED",
                "errorCode", e.getErrorCode(),
                "message", e.getMessage()
            ));
        } catch (IOException e) {
            log.error("Failed to read uploaded PDF: {}", originalFilename, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                "status", "FAILED",
                "errorCode", "IO_ERROR",
                "message", "Failed to process PDF upload."
            ));
        }
    }

    @GetMapping("/{uploadId}/file")
    public ResponseEntity<byte[]> getUploadedPdfFile(@PathVariable String uploadId) {
        String ownerId = SecurityUtils.getCurrentUserId();
        UploadRecord record = uploadRegistry.findByIdAndOwnerId(uploadId, ownerId).orElse(null);
        if (record == null) {
            auditService.logEvent(ownerId, "PDF_DOWNLOAD_DENIED", uploadId, "NOT_FOUND_OR_FORBIDDEN");
            return ResponseEntity.notFound().build();
        }

        byte[] pdfBytes = fileStorageService.downloadFile(record.storagePath());
        if (pdfBytes == null || pdfBytes.length == 0) {
            return ResponseEntity.notFound().build();
        }

        String safeFilename = sanitizeFilename(record.originalFilename());
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + safeFilename + "\"");
        headers.setContentLength(pdfBytes.length);

        auditService.logEvent(ownerId, "PDF_DOWNLOAD", uploadId, "SUCCESS");
        return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
    }

    private String sanitizeFilename(String raw) {
        if (raw == null || raw.isBlank()) {
            return "document.pdf";
        }
        String base = raw.replaceAll("^.*[\\\\/]", "");
        String sanitized = base.replaceAll("[^a-zA-Z0-9._-]", "_");
        if (sanitized.isBlank() || sanitized.equals(".") || sanitized.equals("..")) {
            return "document.pdf";
        }
        return sanitized.length() > 100 ? sanitized.substring(sanitized.length() - 100) : sanitized;
    }
}
