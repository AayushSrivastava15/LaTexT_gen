package com.app.latex.service;

import com.app.latex.compiler.LatexCompileRequest;
import com.app.latex.compiler.LatexCompileResult;
import com.app.latex.compiler.LatexCompiler;
import com.app.latex.config.LatexCompilationProperties;
import com.app.storage.FileStorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;

@Service
public class CompilationJobService {

    private static final Logger log = LoggerFactory.getLogger(CompilationJobService.class);

    private final LatexCompiler latexCompiler;
    private final FileStorageService fileStorageService;
    private final LatexCompilationProperties properties;

    private final Map<String, CompilationJob> jobs = new ConcurrentHashMap<>();
    private final Map<String, String> latestJobForDocument = new ConcurrentHashMap<>();

    private final ExecutorService executorService;

    public CompilationJobService(
            LatexCompiler latexCompiler,
            FileStorageService fileStorageService,
            LatexCompilationProperties properties
    ) {
        this.latexCompiler = latexCompiler;
        this.fileStorageService = fileStorageService;
        this.properties = properties;
        this.executorService = Executors.newFixedThreadPool(
                Math.max(2, properties.getMaxConcurrentJobs()),
                new ThreadFactory() {
                    private int count = 0;
                    @Override
                    public Thread newThread(Runnable r) {
                        Thread t = new Thread(r, "latex-compiler-worker-" + (++count));
                        t.setDaemon(true);
                        return t;
                    }
                }
        );
    }

    public CompilationJob submitJob(String documentId, Long documentVersion, String source, String compiler) {
        String jobId = "cmp-" + UUID.randomUUID().toString().substring(0, 8);
        long version = documentVersion != null ? documentVersion : 1L;
        String selectedCompiler = (compiler != null && !compiler.isBlank()) ? compiler : properties.getCompiler();

        CompilationJob job = new CompilationJob(jobId, documentId, version, selectedCompiler);
        jobs.put(jobId, job);
        latestJobForDocument.put(documentId, jobId);

        log.info("[COMPILATION_QUEUED] Queued compilation: jobId={}, docId={}, version={}",
                jobId, documentId, version);

        Future<?> future = executorService.submit(() -> executeCompilation(job, source));
        job.setFuture(future);

        return job;
    }

    private void executeCompilation(CompilationJob job, String source) {
        String jobId = job.getJobId();
        String docId = job.getDocumentId();
        long version = job.getDocumentVersion();
        long startTime = System.currentTimeMillis();

        try {
            if (job.getStatus() == CompilationStatus.CANCELLED) {
                return;
            }

            // Stage 1: PREPARING (20%)
            job.setStatus(CompilationStatus.PREPARING);
            job.setStage("PREPARING");
            job.setProgress(20);

            LatexCompileRequest request = new LatexCompileRequest(
                    source,
                    docId,
                    version,
                    "main.tex",
                    job.getCompiler(),
                    properties.getTimeoutSeconds(),
                    Collections.emptyMap(),
                    null
            );

            // Stage 2: COMPILING (50%)
            job.setStatus(CompilationStatus.COMPILING);
            job.setStage("COMPILING");
            job.setProgress(50);

            log.info("[COMPILATION_STARTED] Compiling LaTeX source: jobId={}, docId={}, version={}", jobId, docId, version);
            LatexCompileResult result = latexCompiler.compile(request);

            if (job.getStatus() == CompilationStatus.CANCELLED) {
                log.info("[COMPILATION_CANCELLED] Job {} was cancelled during execution", jobId);
                return;
            }

            // Stage 3: PROCESSING_OUTPUT (80%)
            job.setStatus(CompilationStatus.PROCESSING_OUTPUT);
            job.setStage("PROCESSING_OUTPUT");
            job.setProgress(80);
            job.setCompilerLog(result.logContent());
            job.setWarnings(result.warnings());
            job.setDuration(result.durationMs());

            if (!result.success()) {
                job.setStatus(CompilationStatus.FAILED);
                job.setStage("FAILED");
                job.setErrors(result.errors());
                job.setCompletedAt(Instant.now());
                log.warn("[COMPILATION_FAILED] Compilation failed: jobId={}, errors={}", jobId, result.errors().size());
                return;
            }

            // Stage 4: UPLOADING (90%)
            job.setStatus(CompilationStatus.UPLOADING);
            job.setStage("UPLOADING");
            job.setProgress(90);

            byte[] pdfBytes = result.pdfBytes();
            if (pdfBytes != null && pdfBytes.length > 0) {
                String storagePath = String.format("documents/%s/compiled/%s/document.pdf", docId, jobId);
                fileStorageService.uploadFile(
                        storagePath,
                        "application/pdf",
                        new ByteArrayInputStream(pdfBytes),
                        pdfBytes.length
                );
                job.setPdfStoragePath(storagePath);
                job.setSize((long) pdfBytes.length);
            }

            // Stage 5: COMPLETED (100%)
            job.setStatus(CompilationStatus.COMPLETED);
            job.setStage("COMPLETED");
            job.setProgress(100);
            job.setPdfUrl(String.format("/api/documents/%s/pdf", docId));
            job.setPages(result.pages());
            job.setCompletedAt(Instant.now());

            long totalDuration = System.currentTimeMillis() - startTime;
            log.info("[COMPILATION_COMPLETED] Completed successfully: jobId={}, docId={}, version={}, duration={}ms, pages={}",
                    jobId, docId, version, totalDuration, result.pages());

        } catch (Exception e) {
            log.error("[COMPILATION_FAILED] Unhandled compilation error for jobId={}: {}", jobId, e.getMessage(), e);
            job.setStatus(CompilationStatus.FAILED);
            job.setStage("FAILED");
            job.setErrors(List.of(com.app.latex.compiler.CompileError.of(1, "Internal server error during compilation: " + e.getMessage())));
            job.setCompletedAt(Instant.now());
        }
    }

    public CompilationJob getJob(String jobId) {
        return jobs.get(jobId);
    }

    public CompilationJob getLatestJobForDocument(String documentId) {
        String latestJobId = latestJobForDocument.get(documentId);
        return latestJobId != null ? jobs.get(latestJobId) : null;
    }

    public boolean cancelJob(String jobId) {
        CompilationJob job = jobs.get(jobId);
        if (job == null) return false;

        if (job.getStatus() == CompilationStatus.COMPLETED || job.getStatus() == CompilationStatus.FAILED) {
            return false;
        }

        job.setStatus(CompilationStatus.CANCELLED);
        job.setStage("CANCELLED");
        job.setCompletedAt(Instant.now());

        if (job.getFuture() != null) {
            job.getFuture().cancel(true);
        }

        log.info("[COMPILATION_CANCELLED] Cancelled compilation job: jobId={}", jobId);
        return true;
    }

    public List<CompilationJob> getJobsForDocument(String documentId) {
        return jobs.values().stream()
                .filter(j -> j.getDocumentId().equals(documentId))
                .sorted(Comparator.comparing(CompilationJob::getCreatedAt).reversed())
                .toList();
    }
}
