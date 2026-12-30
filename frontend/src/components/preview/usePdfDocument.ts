import { useState, useEffect } from 'react';
import * as pdfjsLib from 'pdfjs-dist';
import { getCurrentIdToken } from '@/lib/api/authFetch';

// Ensure PDF.js worker is configured
if (typeof window !== 'undefined' && !pdfjsLib.GlobalWorkerOptions.workerSrc) {
  pdfjsLib.GlobalWorkerOptions.workerSrc = new URL(
    'pdfjs-dist/build/pdf.worker.min.mjs',
    import.meta.url
  ).toString();
}

export interface UsePdfDocumentResult {
  pdfDoc: any | null;
  numPages: number;
  isLoading: boolean;
  error: Error | null;
}

export function usePdfDocument(pdfUrl: string | null | undefined): UsePdfDocumentResult {
  const [pdfDoc, setPdfDoc] = useState<any | null>(null);
  const [numPages, setNumPages] = useState<number>(1);
  const [isLoading, setIsLoading] = useState<boolean>(false);
  const [error, setError] = useState<Error | null>(null);

  useEffect(() => {
    if (!pdfUrl) {
      setPdfDoc(null);
      setNumPages(1);
      setIsLoading(false);
      setError(null);
      return;
    }

    let isCancelled = false;
    let loadingTask: any = null;
    setIsLoading(true);
    setError(null);

    (async () => {
      const token = await getCurrentIdToken(false);
      if (isCancelled) return;

      loadingTask = pdfjsLib.getDocument({
        url: pdfUrl,
        httpHeaders: token ? { Authorization: `Bearer ${token}` } : undefined,
      });

      loadingTask.promise
        .then((loadedDoc: any) => {
          if (!isCancelled) {
            setPdfDoc(loadedDoc);
            setNumPages(loadedDoc.numPages);
            setIsLoading(false);
          }
        })
        .catch((err: any) => {
          if (!isCancelled) {
            if (err?.name !== 'RenderingCancelledException' && err?.name !== 'AbortException') {
              console.warn('PDF.js failed to load document:', err);
              setError(err instanceof Error ? err : new Error(String(err)));
            }
            setIsLoading(false);
          }
        });
    })();

    return () => {
      isCancelled = true;
      try {
        loadingTask?.destroy();
      } catch (ignored) {}
    };
  }, [pdfUrl]);

  return { pdfDoc, numPages, isLoading, error };
}
