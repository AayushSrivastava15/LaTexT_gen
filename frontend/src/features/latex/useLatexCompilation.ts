import { useEffect, useRef } from 'react';
import { useEditorStore } from '@/app/store/editorStore';
import { authFetch } from '@/lib/api/authFetch';

interface UseLatexCompilationOptions {
  debounceMs?: number;
  autoCompile?: boolean;
}

export function useLatexCompilation(options: UseLatexCompilationOptions = {}) {
  const { debounceMs = 1500, autoCompile = true } = options;

  const {
    document,
    documentVersion,
    latexSource,
    compilationStatus,
    compilationJobId,
    compilationProgress,
    compilationStage,
    compiledDocumentVersion,
    pdfUrl,
    compilationErrors,
    compilationWarnings,
    updateCompilationJob,
    setCompilationStatus,
  } = useEditorStore();

  const debounceTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const pollingTimerRef = useRef<ReturnType<typeof setInterval> | null>(null);
  const activeJobIdRef = useRef<string | null>(null);
  const currentVersionRef = useRef<number>(documentVersion);

  currentVersionRef.current = documentVersion;

  // Cleanup helper
  const stopPolling = () => {
    if (pollingTimerRef.current) {
      clearInterval(pollingTimerRef.current);
      pollingTimerRef.current = null;
    }
  };

  const cancelJob = async (jobId: string) => {
    try {
      await authFetch(`/api/compilations/${encodeURIComponent(jobId)}/cancel`, { method: 'POST' });
    } catch (err) {
      // Ignore network errors on best-effort cancellation
    }
  };

  const startPolling = (jobId: string, version: number) => {
    stopPolling();
    activeJobIdRef.current = jobId;

    pollingTimerRef.current = setInterval(async () => {
      try {
        const res = await authFetch(`/api/compilations/${encodeURIComponent(jobId)}`);
        if (!res.ok) {
          stopPolling();
          return;
        }

        const data = await res.json();

        // Stale result check: If editor version has advanced far past this job, ignore
        updateCompilationJob({
          jobId: data.jobId,
          status: data.status,
          progress: data.progress,
          stage: data.stage,
          pdfUrl: data.pdfUrl,
          documentVersion: data.documentVersion ?? version,
          pages: data.pages,
          errors: data.errors,
          warnings: data.warnings,
          compilerLog: data.compilerLog,
        });

        // Terminate polling on terminal states
        if (['COMPLETED', 'FAILED', 'CANCELLED'].includes(data.status)) {
          stopPolling();
          activeJobIdRef.current = null;
        }
      } catch (err) {
        console.error('Failed to poll compilation job:', err);
        stopPolling();
      }
    }, 600);
  };

  const triggerCompilation = async (overrideSource?: string) => {
    const sourceToCompile = overrideSource ?? latexSource;
    const versionToCompile = currentVersionRef.current;

    if (!sourceToCompile || !sourceToCompile.trim()) return;

    // If an existing job is in-flight, cancel it to avoid redundant queue work
    if (activeJobIdRef.current) {
      cancelJob(activeJobIdRef.current);
      stopPolling();
    }

    setCompilationStatus('PREPARING');

    try {
      const res = await authFetch(`/api/documents/${encodeURIComponent(document.id)}/compile`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          compiler: 'XELATEX',
          source: sourceToCompile,
          version: versionToCompile,
        }),
      });

      if (!res.ok) {
        const errJson = await res.json().catch(() => ({}));
        updateCompilationJob({
          jobId: 'failed-' + Date.now(),
          status: 'FAILED',
          stage: 'FAILED',
          documentVersion: versionToCompile,
          errors: [{ line: 1, message: errJson.error || 'Compilation request failed' }],
        });
        return;
      }

      const data = await res.json();
      updateCompilationJob({
        jobId: data.jobId,
        status: data.status || 'QUEUED',
        stage: 'QUEUED',
        progress: 10,
        documentVersion: versionToCompile,
      });

      startPolling(data.jobId, versionToCompile);
    } catch (err: any) {
      updateCompilationJob({
        jobId: 'err-' + Date.now(),
        status: 'FAILED',
        stage: 'FAILED',
        documentVersion: versionToCompile,
        errors: [{ line: 1, message: err?.message || 'Network error triggering compilation' }],
      });
    }
  };

  // Debounced auto-compilation on source or version change
  useEffect(() => {
    if (!autoCompile) return;
    if (!latexSource || !latexSource.trim()) return;

    if (debounceTimerRef.current) {
      clearTimeout(debounceTimerRef.current);
    }

    // Indicate that compilation is scheduled
    setCompilationStatus('QUEUED');

    debounceTimerRef.current = setTimeout(() => {
      triggerCompilation();
    }, debounceMs);

    return () => {
      if (debounceTimerRef.current) {
        clearTimeout(debounceTimerRef.current);
      }
    };
  }, [latexSource, documentVersion, autoCompile, debounceMs]);

  // Clean up timers on unmount
  useEffect(() => {
    return () => {
      if (debounceTimerRef.current) clearTimeout(debounceTimerRef.current);
      stopPolling();
    };
  }, []);

  return {
    compilationStatus,
    compilationJobId,
    compilationProgress,
    compilationStage,
    compiledDocumentVersion,
    documentVersion,
    pdfUrl,
    compilationErrors,
    compilationWarnings,
    triggerCompilation,
    isCompiling: ['QUEUED', 'PREPARING', 'COMPILING', 'PROCESSING_OUTPUT', 'UPLOADING'].includes(
      compilationStatus
    ),
  };
}
