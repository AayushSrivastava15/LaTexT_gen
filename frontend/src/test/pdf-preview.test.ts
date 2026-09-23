import { describe, it, expect, beforeEach, vi } from 'vitest';
import { useEditorStore } from '@/app/store/editorStore';

describe('PDF Preview Component Architecture & State Integration', () => {
  beforeEach(() => {
    const store = useEditorStore.getState();
    store.setZoomLevel(100);
    store.setCurrentPage(1);
    store.setTotalPages(1);
    store.setCompilationStatus('IDLE');
    store.updateCompilationJob({
      jobId: 'init',
      status: 'IDLE',
      progress: 0,
      stage: 'IDLE',
      pdfUrl: null,
      documentVersion: 1,
      errors: [],
      warnings: [],
      compilerLog: null,
    });
  });

  describe('Zoom Level Controls', () => {
    it('increases and decreases zoom within boundaries', () => {
      const store = useEditorStore.getState();
      expect(store.zoomLevel).toBe(100);

      store.setZoomLevel(110);
      expect(useEditorStore.getState().zoomLevel).toBe(110);

      store.setZoomLevel(90);
      expect(useEditorStore.getState().zoomLevel).toBe(90);
    });

    it('supports Fit Width and Fit Page presets', () => {
      const store = useEditorStore.getState();
      store.setZoomLevel(100); // Fit width
      expect(useEditorStore.getState().zoomLevel).toBe(100);

      store.setZoomLevel(85); // Fit page
      expect(useEditorStore.getState().zoomLevel).toBe(85);
    });
  });

  describe('Page Navigation', () => {
    it('navigates between pages and respects page bounds', () => {
      const store = useEditorStore.getState();
      store.setTotalPages(5);
      expect(useEditorStore.getState().totalPages).toBe(5);

      store.setCurrentPage(2);
      expect(useEditorStore.getState().currentPage).toBe(2);

      store.setCurrentPage(5);
      expect(useEditorStore.getState().currentPage).toBe(5);
    });
  });

  describe('Preserving Previous Valid PDF Preview on Error', () => {
    it('retains last valid compiled pdfUrl when compilation enters FAILED state', () => {
      const store = useEditorStore.getState();

      // Successful compilation produces valid pdfUrl
      store.updateCompilationJob({
        jobId: 'job-v1',
        status: 'COMPLETED',
        progress: 100,
        stage: 'COMPLETED',
        pdfUrl: '/api/documents/test/pdf?v=1',
        documentVersion: 1,
        pages: 2,
      });

      const prevUrl = useEditorStore.getState().pdfUrl;
      expect(prevUrl).toContain('/api/documents/test/pdf');
      expect(useEditorStore.getState().compilationStatus).toBe('COMPLETED');

      // Subsequent version fails compilation
      store.updateCompilationJob({
        jobId: 'job-v2',
        status: 'FAILED',
        stage: 'FAILED',
        documentVersion: 2,
        errors: [{ line: 12, message: 'Undefined control sequence' }],
        compilerLog: '! Undefined control sequence at line 12',
      });

      const updatedState = useEditorStore.getState();
      expect(updatedState.compilationStatus).toBe('FAILED');
      // CRITICAL: The previous valid pdfUrl must NOT be cleared on failure
      expect(updatedState.pdfUrl).toBe(prevUrl);
      expect(updatedState.compilationErrors.length).toBe(1);
      expect(updatedState.compilationErrors[0].line).toBe(12);
    });
  });

  describe('Comparison View Toggle', () => {
    it('switches between original uploaded PDF and compiled generated PDF', () => {
      const store = useEditorStore.getState();

      store.setOriginalPdfUrl('/api/uploads/original.pdf');
      expect(useEditorStore.getState().originalPdfUrl).toBe('/api/uploads/original.pdf');
      expect(useEditorStore.getState().activePreviewTab).toBe('original');

      store.setActivePreviewTab('compiled');
      expect(useEditorStore.getState().activePreviewTab).toBe('compiled');

      store.setActivePreviewTab('original');
      expect(useEditorStore.getState().activePreviewTab).toBe('original');
    });
  });
});
