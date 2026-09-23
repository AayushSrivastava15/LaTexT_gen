import { describe, it, expect, beforeEach } from 'vitest';
import { useEditorStore } from '@/app/store/editorStore';
import { LatexPreambleBuilder } from '@/features/latex/LatexPreambleBuilder';
import type { DocumentModel } from '@/types/document';

describe('Part 4: LaTeX Compilation Pipeline & State Management', () => {
  beforeEach(() => {
    // Reset store to known state
    const store = useEditorStore.getState();
    store.setCompilationStatus('IDLE');
    store.updateCompilationJob({
      jobId: 'initial',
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

  describe('LatexPreambleBuilder - XeLaTeX & Fontspec', () => {
    it('generates standard XeLaTeX preamble with fontspec and deduplicated packages', () => {
      const doc: DocumentModel = {
        id: 'doc-preamble-test',
        title: 'Machine Learning Research',
        version: 1,
        metadata: { createdAt: '', updatedAt: '', author: 'Dr. Test' },
        blocks: [],
        settings: {
          documentClass: 'article',
          fontSize: '12pt',
          paperSize: 'a4paper',
          lineSpacing: 1.5,
          fontFamily: 'Inter',
          margins: { top: '1.2in', bottom: '1.2in', left: '1.2in', right: '1.2in' },
        },
      };

      const builder = LatexPreambleBuilder.fromDocument(doc, {
        compiler: 'xelatex',
        includeTitle: true,
        extraPackages: ['xcolor', 'amsmath', 'fontspec'], // fontspec intentionally duplicated
      });

      const header = builder.buildHeader();

      expect(header).toContain('\\documentclass[12pt]{article}');
      expect(header).toContain('\\usepackage{fontspec}');
      expect(header).toContain('\\usepackage{geometry}');
      expect(header).toContain('\\usepackage{hyperref}');
      expect(header).toContain('\\usepackage{enumitem}');
      expect(header).toContain('\\geometry{margin=1.2in}');
      expect(header).toContain('\\title{Machine Learning Research}');

      // Ensure no duplicate packages
      const fontspecOccurrences = (header.match(/\\usepackage\{fontspec\}/g) || []).length;
      expect(fontspecOccurrences).toBe(1);
    });

    it('generates footer cleanly', () => {
      const builder = new LatexPreambleBuilder('xelatex');
      expect(builder.buildFooter().trim()).toBe('\\end{document}');
    });
  });

  describe('EditorStore - Version Consistency & Race Condition Immunity', () => {
    it('increments documentVersion on document changes', () => {
      const initialVersion = useEditorStore.getState().documentVersion;
      useEditorStore.getState().updateTitle('Updated Document Title');
      const newVersion = useEditorStore.getState().documentVersion;
      expect(newVersion).toBeGreaterThan(initialVersion);
    });

    it('updates compiled preview when job completes for latest document version', () => {
      const store = useEditorStore.getState();
      const testVersion = store.documentVersion;

      store.updateCompilationJob({
        jobId: 'cmp-v1',
        status: 'COMPLETED',
        progress: 100,
        stage: 'COMPLETED',
        pdfUrl: '/api/documents/test-doc/pdf',
        documentVersion: testVersion,
        pages: 3,
        errors: [],
      });

      const stateAfter = useEditorStore.getState();
      expect(stateAfter.compilationStatus).toBe('COMPLETED');
      expect(stateAfter.compiledDocumentVersion).toBe(testVersion);
      expect(stateAfter.pdfUrl).toContain('/api/documents/test-doc/pdf');
      expect(stateAfter.totalPages).toBe(3);
    });

    it('PREVENTS STALE RESULTS: older job cannot overwrite newer compiled preview', () => {
      const store = useEditorStore.getState();

      // Step 1: Version 15 finishes first
      store.updateCompilationJob({
        jobId: 'cmp-v15',
        status: 'COMPLETED',
        progress: 100,
        stage: 'COMPLETED',
        pdfUrl: '/api/documents/test-doc/pdf?v=15',
        documentVersion: 15,
        pages: 2,
      });

      expect(useEditorStore.getState().compiledDocumentVersion).toBe(15);
      expect(useEditorStore.getState().pdfUrl).toContain('v=15');

      // Step 2: Version 14 (which started earlier and took longer) finishes later
      store.updateCompilationJob({
        jobId: 'cmp-v14',
        status: 'COMPLETED',
        progress: 100,
        stage: 'COMPLETED',
        pdfUrl: '/api/documents/test-doc/pdf?v=14',
        documentVersion: 14,
        pages: 1,
      });

      // The preview MUST remain version 15!
      const finalState = useEditorStore.getState();
      expect(finalState.compiledDocumentVersion).toBe(15);
      expect(finalState.pdfUrl).toContain('v=15');
    });

    it('captures compilation errors and highlights error lines', () => {
      const store = useEditorStore.getState();

      store.updateCompilationJob({
        jobId: 'cmp-err',
        status: 'FAILED',
        progress: 100,
        stage: 'FAILED',
        documentVersion: 2,
        errors: [
          { line: 42, message: 'Undefined control sequence \\badmacro', errorType: 'UNDEFINED_CONTROL_SEQUENCE' },
        ],
      });

      const state = useEditorStore.getState();
      expect(state.compilationStatus).toBe('FAILED');
      expect(state.compilationErrors).toHaveLength(1);
      expect(state.compilationErrors[0].line).toBe(42);

      // Trigger line highlight navigation
      store.setHighlightedLatexLine(42);
      expect(useEditorStore.getState().highlightedLatexLine).toBe(42);
    });
  });
});
