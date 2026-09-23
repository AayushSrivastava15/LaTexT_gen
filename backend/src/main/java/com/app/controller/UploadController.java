package com.app.controller;

import com.app.pdf.validation.PdfValidationService;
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

    public UploadController(
            FileStorageService fileStorageService,
            PdfValidationService validationService,
            UploadRegistry uploadRegistry
    ) {
        this.fileStorageService = fileStorageService;
        this.validationService = validationService;
        this.uploadRegistry = uploadRegistry;
    }

    @PostMapping(value = "/pdf", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> uploadPdf(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of(
                "status", "FAILED",
                "errorCode", "PDF_EMPTY",
                "message", "Uploaded PDF file cannot be empty."
            ));
        }

        String rawOriginalFilename = file.getOriginalFilename() != null ? file.getOriginalFilename() : "document.pdf";
        // Sanitize original filename (remove directory path components for security)
        String originalFilename = rawOriginalFilename.replaceAll("^.*[\\\\/]", "");

        try {
            byte[] fileBytes = file.getBytes();

            // Perform upfront validation
            validationService.validate(fileBytes, originalFilename);

            // Generate UUID-based internal storage path (untrusted input protection)
            String uploadId = "upl-" + UUID.randomUUID().toString().substring(0, 8);
            String storageName = UUID.randomUUID().toString() + ".pdf";
            String storagePath = String.format("uploads/%s/%s", uploadId, storageName);

            fileStorageService.uploadFile(
                storagePath,
                "application/pdf",
                file.getInputStream(),
                fileBytes.length
            );

            // Register upload metadata
            UploadRecord record = new UploadRecord(
                uploadId,
                originalFilename,
                storagePath,
                fileBytes.length,
                "application/pdf",
                Instant.now()
            );
            uploadRegistry.register(record);

            log.info("PDF uploaded successfully: {} [uploadId: {}, size: {} bytes]", originalFilename, uploadId, fileBytes.length);

            return ResponseEntity.ok(Map.of(
                "uploadId", uploadId,
                "fileName", originalFilename,
                "size", fileBytes.length,
                "status", "UPLOADED"
            ));

        } catch (com.app.pdf.exception.PdfValidationException e) {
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
                "message", "Failed to process PDF upload: " + e.getMessage()
            ));
        }
    }

    @GetMapping("/{uploadId}/file")
    public ResponseEntity<byte[]> getUploadedPdfFile(@PathVariable String uploadId) {
        UploadRecord record = uploadRegistry.findById(uploadId).orElse(null);
        if (record == null) {
            return ResponseEntity.notFound().build();
        }

        byte[] pdfBytes = fileStorageService.downloadFile(record.storagePath());
        if (pdfBytes == null || pdfBytes.length == 0) {
            return ResponseEntity.notFound().build();
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDispositionFormData("inline", record.originalFilename());
        headers.setContentLength(pdfBytes.length);

        return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
    }
}
