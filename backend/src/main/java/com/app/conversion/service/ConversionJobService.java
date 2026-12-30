package com.app.conversion.service;

import com.app.conversion.model.ConversionJob;
import com.app.conversion.model.ConversionStatus;
import com.app.document.model.CanonicalDocument;
import com.app.document.repository.DocumentRepository;
import com.app.exception.ResourceNotFoundException;
import com.app.latex.generator.LatexGenerator;
import com.app.pdf.analyzer.PdfAnalyzer;
import com.app.pdf.exception.PdfValidationException;
import com.app.pdf.model.PdfAnalysisReport;
import com.app.pdf.reconstructor.PdfStructureReconstructor;
import com.app.pdf.reconstructor.PdfToDocumentMapper;
import com.app.pdf.validation.PdfValidationService;
import com.app.security.SecurityAuditService;
import com.app.storage.FileStorageService;
import com.app.storage.UploadRegistry;
import com.app.storage.model.UploadRecord;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class ConversionJobService {

    private static final Logger log = LoggerFactory.getLogger(ConversionJobService.class);

    private final ConcurrentHashMap<String, ConversionJob> jobs = new ConcurrentHashMap<>();
    private final UploadRegistry uploadRegistry;
    private final FileStorageService fileStorageService;
    private final PdfValidationService validationService;
    private final PdfAnalyzer pdfAnalyzer;
    private final PdfStructureReconstructor structureReconstructor;
    private final PdfToDocumentMapper documentMapper;
    private final LatexGenerator latexGenerator;
    private final DocumentRepository documentRepository;
    private final SecurityAuditService auditService;

    private final AtomicInteger workerCount = new AtomicInteger(0);
    private final ExecutorService executor = Executors.newFixedThreadPool(4, r -> {
        Thread t = new Thread(r, "pdf-conversion-worker-" + workerCount.incrementAndGet());
        t.setDaemon(true);
        return t;
    });

    @PreDestroy
    public void shutdown() {
        executor.shutdownNow();
    }

    public ConversionJobService(
            UploadRegistry uploadRegistry,
            FileStorageService fileStorageService,
            PdfValidationService validationService,
            PdfAnalyzer pdfAnalyzer,
            PdfStructureReconstructor structureReconstructor,
            PdfToDocumentMapper documentMapper,
            LatexGenerator latexGenerator,
            DocumentRepository documentRepository,
            SecurityAuditService auditService
    ) {
        this.uploadRegistry = uploadRegistry;
        this.fileStorageService = fileStorageService;
        this.validationService = validationService;
        this.pdfAnalyzer = pdfAnalyzer;
        this.structureReconstructor = structureReconstructor;
        this.documentMapper = documentMapper;
        this.latexGenerator = latexGenerator;
        this.documentRepository = documentRepository;
        this.auditService = auditService;
    }

    public ConversionJob createJob(String uploadId, String ownerId) {
        UploadRecord record = uploadRegistry.findByIdAndOwnerId(uploadId, ownerId)
            .orElseThrow(() -> {
                auditService.logEvent(ownerId, "CONVERSION_CREATE_DENIED", uploadId, "NOT_FOUND_OR_FORBIDDEN");
                return new ResourceNotFoundException("Upload not found with ID: " + uploadId);
            });

        String conversionId = "conv-" + UUID.randomUUID().toString().substring(0, 8);
        ConversionJob job = new ConversionJob(conversionId, ownerId, uploadId, record.originalFilename(), record.storagePath());
        jobs.put(conversionId, job);
        auditService.logEvent(ownerId, "CONVERSION_CREATE", conversionId, "SUCCESS");
        log.info("Created conversion job [{}] for upload [{}] ({})", conversionId, uploadId, record.originalFilename());
        return job;
    }

    public Optional<ConversionJob> getJobForOwner(String conversionId, String ownerId) {
        ConversionJob job = jobs.get(conversionId);
        if (job == null || ownerId == null || !ownerId.equals(job.getOwnerId())) {
            return Optional.empty();
        }
        return Optional.of(job);
    }

    public CompletableFuture<ConversionJob> startConversion(String conversionId) {
        ConversionJob job = jobs.get(conversionId);
        if (job == null) {
            throw new ResourceNotFoundException("Conversion job not found: " + conversionId);
        }

        return CompletableFuture.supplyAsync(() -> executePipeline(job), executor);
    }

    private ConversionJob executePipeline(ConversionJob job) {
        job.setStatus(ConversionStatus.PROCESSING);
        job.setProgress(10);
        job.setStage("Fetching PDF from storage");
        log.info("Starting execution for conversion job [{}]", job.getId());

        try {
            byte[] pdfBytes = fileStorageService.downloadFile(job.getStoragePath());
            if (pdfBytes == null || pdfBytes.length == 0) {
                throw new PdfValidationException("PDF_NOT_FOUND", "Unable to read uploaded file from storage.");
            }

            job.setProgress(20);
            job.setStage("Validating PDF");
            validationService.validate(pdfBytes, job.getOriginalFilename());

            job.setProgress(35);
            job.setStage("Analyzing PDF");
            PdfAnalysisReport analysisReport = pdfAnalyzer.analyze(pdfBytes, job.getOriginalFilename());

            job.setProgress(55);
            job.setStage("Extracting layout");

            job.setProgress(70);
            job.setStage("Reconstructing document");
            PdfStructureReconstructor.ReconstructedDocument reconstructed = structureReconstructor.reconstruct(analysisReport);

            CanonicalDocument canonicalDoc = documentMapper.mapToCanonicalDocument(
                analysisReport,
                reconstructed,
                job.getOriginalFilename()
            );
            canonicalDoc.setOwnerId(job.getOwnerId());

            job.setProgress(85);
            job.setStage("Generating LaTeX");
            latexGenerator.generate(canonicalDoc);

            documentRepository.save(canonicalDoc);

            job.setProgress(100);
            job.setStage("Completed");
            job.setStatus(ConversionStatus.COMPLETED);
            job.setDocumentId(canonicalDoc.getId());
            job.setConfidence(reconstructed.confidence());
            job.setWarnings(reconstructed.warnings());
            job.setCompletedAt(Instant.now());

            log.info("Conversion job [{}] completed successfully. DocumentId: {}, Confidence: {}",
                job.getId(), canonicalDoc.getId(), job.getConfidence());
            return job;

        } catch (PdfValidationException e) {
            log.warn("Conversion job [{}] validation failed: [{}] {}", job.getId(), e.getErrorCode(), e.getMessage());
            job.setStatus(ConversionStatus.FAILED);
            job.setErrorCode(e.getErrorCode());
            job.setErrorMessage(e.getMessage());
            job.setCompletedAt(Instant.now());
            return job;

        } catch (Exception e) {
            log.error("Conversion job [{}] encountered unexpected failure", job.getId(), e);
            job.setStatus(ConversionStatus.FAILED);
            job.setErrorCode("INTERNAL_CONVERSION_ERROR");
            job.setErrorMessage("An unexpected error occurred during PDF conversion.");
            job.setCompletedAt(Instant.now());
            return job;
        }
    }
}
