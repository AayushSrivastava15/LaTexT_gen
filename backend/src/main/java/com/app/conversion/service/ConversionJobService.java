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
import com.app.storage.FileStorageService;
import com.app.storage.UploadRegistry;
import com.app.storage.model.UploadRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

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

    private final ExecutorService executor = Executors.newFixedThreadPool(4);

    public ConversionJobService(
            UploadRegistry uploadRegistry,
            FileStorageService fileStorageService,
            PdfValidationService validationService,
            PdfAnalyzer pdfAnalyzer,
            PdfStructureReconstructor structureReconstructor,
            PdfToDocumentMapper documentMapper,
            LatexGenerator latexGenerator,
            DocumentRepository documentRepository
    ) {
        this.uploadRegistry = uploadRegistry;
        this.fileStorageService = fileStorageService;
        this.validationService = validationService;
        this.pdfAnalyzer = pdfAnalyzer;
        this.structureReconstructor = structureReconstructor;
        this.documentMapper = documentMapper;
        this.latexGenerator = latexGenerator;
        this.documentRepository = documentRepository;
    }

    public ConversionJob createJob(String uploadId) {
        UploadRecord record = uploadRegistry.findById(uploadId)
            .orElseThrow(() -> new ResourceNotFoundException("Upload not found with ID: " + uploadId));

        String conversionId = "conv-" + UUID.randomUUID().toString().substring(0, 8);
        ConversionJob job = new ConversionJob(conversionId, uploadId, record.originalFilename(), record.storagePath());
        jobs.put(conversionId, job);
        log.info("Created conversion job [{}] for upload [{}] ({})", conversionId, uploadId, record.originalFilename());
        return job;
    }

    public Optional<ConversionJob> getJob(String conversionId) {
        return Optional.ofNullable(jobs.get(conversionId));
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
            // 1. Download file bytes from storage abstraction
            byte[] pdfBytes = fileStorageService.downloadFile(job.getStoragePath());
            if (pdfBytes == null || pdfBytes.length == 0) {
                throw new PdfValidationException("PDF_NOT_FOUND", "Unable to read file from storage at: " + job.getStoragePath());
            }

            // 2. Validate PDF integrity, security, and page boundaries
            job.setProgress(20);
            job.setStage("Validating PDF");
            validationService.validate(pdfBytes, job.getOriginalFilename());

            // 3. Analyze PDF structure and layout metrics
            job.setProgress(35);
            job.setStage("Analyzing PDF");
            PdfAnalysisReport analysisReport = pdfAnalyzer.analyze(pdfBytes, job.getOriginalFilename());

            // 4. Extract layout and geometric columns
            job.setProgress(55);
            job.setStage("Extracting layout");

            // 5. Reconstruct semantic AST
            job.setProgress(70);
            job.setStage("Reconstructing document");
            PdfStructureReconstructor.ReconstructedDocument reconstructed = structureReconstructor.reconstruct(analysisReport);

            // 6. Map to Canonical Document Model
            CanonicalDocument canonicalDoc = documentMapper.mapToCanonicalDocument(
                analysisReport,
                reconstructed,
                job.getOriginalFilename()
            );

            // 7. Verify LaTeX generation and attach source
            job.setProgress(85);
            job.setStage("Generating LaTeX");
            latexGenerator.generate(canonicalDoc);

            // 8. Persist document
            documentRepository.save(canonicalDoc);

            // 9. Mark Completed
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
            log.error("Conversion job [{}] encountered unexpected failure: {}", job.getId(), e.getMessage(), e);
            job.setStatus(ConversionStatus.FAILED);
            job.setErrorCode("INTERNAL_CONVERSION_ERROR");
            job.setErrorMessage("An unexpected error occurred during PDF conversion: " + e.getMessage());
            job.setCompletedAt(Instant.now());
            return job;
        }
    }
}
