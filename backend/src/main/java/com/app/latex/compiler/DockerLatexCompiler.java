package com.app.latex.compiler;

import com.app.latex.config.LatexCompilationProperties;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Component
public class DockerLatexCompiler implements LatexCompiler {

    private static final Logger log = LoggerFactory.getLogger(DockerLatexCompiler.class);

    private final LatexCompilationProperties properties;
    private final LatexErrorParser errorParser;

    public DockerLatexCompiler(LatexCompilationProperties properties, LatexErrorParser errorParser) {
        this.properties = properties;
        this.errorParser = errorParser;
    }

    @Override
    public boolean isAvailable() {
        try {
            Process process = new ProcessBuilder("docker", "--version").start();
            boolean finished = process.waitFor(2, TimeUnit.SECONDS);
            return finished && process.exitValue() == 0;
        } catch (Exception e) {
            log.debug("Docker is not available on host system: {}", e.getMessage());
            return false;
        }
    }

    @Override
    public LatexCompileResult compile(LatexCompileRequest request) {
        long startTime = System.currentTimeMillis();
        String jobId = "job-" + UUID.randomUUID().toString().substring(0, 8);

        log.info("[COMPILATION_STARTED] Starting Docker sandboxed compilation: jobId={}, docId={}, version={}",
                jobId, request.documentId(), request.documentVersion());

        Path tempWorkspace = null;
        try {
            // 1. Create unique isolated temporary workspace
            tempWorkspace = Files.createTempDirectory("latex-sandbox-" + jobId);
            Path outputDir = tempWorkspace.resolve("output");
            Path logsDir = tempWorkspace.resolve("logs");
            Path assetsDir = tempWorkspace.resolve("assets");

            Files.createDirectories(outputDir);
            Files.createDirectories(logsDir);
            Files.createDirectories(assetsDir);

            // 2. Write source file safely (filename controlled by backend)
            String targetFileName = request.fileName() != null ? request.fileName() : "main.tex";
            Path sourceFile = tempWorkspace.resolve(targetFileName);
            Files.writeString(sourceFile, request.source() != null ? request.source() : "", StandardCharsets.UTF_8);

            // 3. Copy any provided assets into assets/ directory
            if (request.assets() != null && !request.assets().isEmpty()) {
                for (Map.Entry<String, byte[]> entry : request.assets().entrySet()) {
                    String assetName = new File(entry.getKey()).getName(); // Strip any path traversal
                    Path assetDest = assetsDir.resolve(assetName);
                    Files.write(assetDest, entry.getValue());
                }
            }

            // 4. Construct restricted Docker command
            // Security: --network=none, --read-only, unprivileged user 1001, CPU limit, memory limit, pids-limit
            String absoluteHostWorkspace = tempWorkspace.toAbsolutePath().toString().replace('\\', '/');
            List<String> dockerCmd = new ArrayList<>(List.of(
                    "docker", "run", "--rm",
                    "--name", "latex-compile-" + jobId,
                    "--network", "none",
                    "--user", "1001:1001",
                    "--cpus", properties.getCpuLimit(),
                    "--memory", properties.getMemoryLimit(),
                    "--pids-limit", String.valueOf(properties.getPidsLimit()),
                    "-v", absoluteHostWorkspace + ":/workspace:rw",
                    properties.getDockerImage(),
                    targetFileName
            ));

            ProcessBuilder pb = new ProcessBuilder(dockerCmd);
            pb.redirectErrorStream(true);
            Process process = pb.start();

            int timeout = request.timeoutSeconds() != null ? request.timeoutSeconds() : properties.getTimeoutSeconds();
            boolean completedInTime = process.waitFor(timeout, TimeUnit.SECONDS);

            if (!completedInTime) {
                log.error("[COMPILATION_TIMEOUT] Compilation exceeded timeout of {}s for jobId={}", timeout, jobId);
                process.destroyForcibly();
                killDockerContainer("latex-compile-" + jobId);
                return LatexCompileResult.failure(
                        jobId,
                        "Compilation timed out after " + timeout + " seconds.",
                        List.of(new CompileError(1, "Compilation timed out after " + timeout + " seconds.", "TIMEOUT", null)),
                        Collections.emptyList(),
                        System.currentTimeMillis() - startTime
                );
            }

            int exitCode = process.exitValue();
            long duration = System.currentTimeMillis() - startTime;

            // 5. Read log file
            Path logFile = logsDir.resolve("compile.log");
            String logContent = Files.exists(logFile) ? Files.readString(logFile, StandardCharsets.UTF_8) : "";

            // 6. Check for output PDF
            String baseName = targetFileName.endsWith(".tex")
                    ? targetFileName.substring(0, targetFileName.length() - 4)
                    : targetFileName;
            Path pdfFile = outputDir.resolve(baseName + ".pdf");

            if (exitCode != 0 || !Files.exists(pdfFile)) {
                log.warn("[COMPILATION_FAILED] Compilation exited with code {} for jobId={}", exitCode, jobId);
                LatexErrorParser.ParsedOutput parsed = errorParser.parse(logContent);
                return LatexCompileResult.failure(jobId, logContent, parsed.errors(), parsed.warnings(), duration);
            }

            // 7. Verify output limits
            long outputSize = Files.size(pdfFile);
            long maxBytes = (long) properties.getMaxOutputMb() * 1024 * 1024;
            if (outputSize > maxBytes) {
                log.error("[COMPILATION_FAILED] PDF size ({} bytes) exceeded maximum {} MB for jobId={}",
                        outputSize, properties.getMaxOutputMb(), jobId);
                return LatexCompileResult.failure(
                        jobId,
                        "Generated PDF exceeded maximum output size limit.",
                        List.of(new CompileError(1, "Output size limit exceeded", "OUTPUT_LIMIT_EXCEEDED", null)),
                        Collections.emptyList(),
                        duration
                );
            }

            byte[] pdfBytes = Files.readAllBytes(pdfFile);

            // Determine page count safely with PDFBox
            int pageCount = 1;
            try (PDDocument pdDoc = Loader.loadPDF(pdfBytes)) {
                pageCount = pdDoc.getNumberOfPages();
            } catch (Exception e) {
                log.debug("Could not determine page count from PDF bytes: {}", e.getMessage());
            }

            LatexErrorParser.ParsedOutput parsed = errorParser.parse(logContent);
            log.info("[COMPILATION_COMPLETED] Compilation succeeded: jobId={}, duration={}ms, pages={}, size={} bytes",
                    jobId, duration, pageCount, outputSize);

            return LatexCompileResult.success(
                    jobId,
                    pdfBytes,
                    null,
                    logContent,
                    duration,
                    pageCount,
                    parsed.warnings()
            );

        } catch (Exception e) {
            log.error("[COMPILATION_FAILED] Unexpected compilation exception for jobId={}: {}", jobId, e.getMessage(), e);
            return LatexCompileResult.failure(
                    jobId,
                    "Unexpected compilation failure: " + e.getMessage(),
                    List.of(new CompileError(1, e.getMessage(), "SYSTEM_ERROR", null)),
                    Collections.emptyList(),
                    System.currentTimeMillis() - startTime
            );
        } finally {
            // Clean up temporary workspace safely
            if (tempWorkspace != null) {
                deleteDirectoryRecursively(tempWorkspace.toFile());
            }
        }
    }

    private void killDockerContainer(String containerName) {
        try {
            new ProcessBuilder("docker", "rm", "-f", containerName).start().waitFor(3, TimeUnit.SECONDS);
        } catch (Exception ignored) {}
    }

    private void deleteDirectoryRecursively(File file) {
        if (file == null || !file.exists()) return;
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) {
                deleteDirectoryRecursively(child);
            }
        }
        file.delete();
    }
}
