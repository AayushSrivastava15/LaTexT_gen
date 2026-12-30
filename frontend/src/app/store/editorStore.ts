import { create } from 'zustand';
import type { DocumentModel, Block, ConversionResult } from '@/types/document';
import { TiptapDocumentMapper } from '@/lib/editor/tiptap-document-mapper';
import { LatexGenerator } from '@/features/latex/LatexGenerator';
import { createDocumentFromTemplate } from '@/constants/templates';
import { documentPersistenceService } from '@/lib/editor/DocumentPersistenceService';
import { authFetch } from '@/lib/api/authFetch';

export type SaveStatus = 'Saved' | 'Saving...' | 'Unsaved';
export type MobileTab = 'rich' | 'latex' | 'preview';
export type CompilationStatus =
  | 'IDLE'
  | 'QUEUED'
  | 'PREPARING'
  | 'COMPILING'
  | 'PROCESSING_OUTPUT'
  | 'UPLOADING'
  | 'COMPLETED'
  | 'FAILED'
  | 'CANCELLED';

export interface CompilationErrorItem {
  line?: number;
  message: string;
  errorType?: string;
  rawSnippet?: string;
}

interface PanelState {
  showRichEditor: boolean;
  showLatexEditor: boolean;
  showPdfPreview: boolean;
}

interface EditorState {
  // Document state
  document: DocumentModel;
  documentVersion: number;
  tiptapJson: any;
  latexSource: string;
  warnings: string[];
  isGenerating: boolean;
  isDirty: boolean;
  saveStatus: SaveStatus;
  lastSavedAt: string | null;

  // Workspace layout state
  panels: PanelState;
  panelWidths: { rich: number; latex: number; preview: number };
  activeMobileTab: MobileTab;

  // PDF Preview State
  zoomLevel: number;
  pdfUrl: string | null;
  originalPdfUrl: string | null;
  activePreviewTab: 'original' | 'compiled';
  conversionConfidence: number | null;
  currentPage: number;
  totalPages: number;

  // Compilation Pipeline State (Part 4)
  compilationStatus: CompilationStatus;
  compilationJobId: string | null;
  compilationProgress: number;
  compilationStage: string;
  compiledDocumentVersion: number | null;
  compilationErrors: CompilationErrorItem[];
  compilationWarnings: string[];
  compilationLog: string | null;
  highlightedLatexLine: number | null;

  // Actions
  setDocument: (document: DocumentModel) => void;
  updateTitle: (title: string) => void;
  onTiptapUpdate: (tiptapJson: any) => void;
  setLatexSource: (latex: string) => void;
  setSaveStatus: (status: SaveStatus) => void;
  togglePanel: (panel: keyof PanelState) => void;
  setPanelWidths: (widths: { rich: number; latex: number; preview: number }) => void;
  setActiveMobileTab: (tab: MobileTab) => void;
  setZoomLevel: (zoom: number) => void;
  setCurrentPage: (page: number) => void;
  setTotalPages: (pages: number) => void;
  setOriginalPdfUrl: (url: string | null) => void;
  setActivePreviewTab: (tab: 'original' | 'compiled') => void;
  setConversionConfidence: (conf: number | null) => void;
  regenerateLatex: () => void;
  copyLatexToClipboard: () => Promise<boolean>;
  downloadTexFile: () => void;
  downloadPdfFile: () => Promise<void>;
  saveDocument: () => Promise<void>;

  // Compilation Actions
  setCompilationStatus: (status: CompilationStatus) => void;
  updateCompilationJob: (job: {
    jobId: string;
    status: CompilationStatus;
    progress?: number;
    stage?: string;
    pdfUrl?: string | null;
    documentVersion?: number;
    pages?: number;
    errors?: CompilationErrorItem[];
    warnings?: string[];
    compilerLog?: string | null;
  }) => void;
  setHighlightedLatexLine: (line: number | null) => void;
}

// Initial starter document
const initialDoc: DocumentModel = createDocumentFromTemplate('resume', 'Senior Software Engineer Resume');
const initialResult = LatexGenerator.generate(initialDoc);

export const useEditorStore = create<EditorState>((set, get) => ({
  document: initialDoc,
  documentVersion: 1,
  tiptapJson: null,
  latexSource: initialResult.latexSource,
  warnings: initialResult.warnings,
  isGenerating: false,
  isDirty: false,
  saveStatus: 'Saved',
  lastSavedAt: new Date().toLocaleTimeString(),

  panels: {
    showRichEditor: true,
    showLatexEditor: true,
    showPdfPreview: true,
  },
  panelWidths: {
    rich: 38,
    latex: 34,
    preview: 28,
  },
  activeMobileTab: 'rich',

  zoomLevel: 100,
  pdfUrl: null,
  originalPdfUrl: null,
  activePreviewTab: 'compiled',
  conversionConfidence: null,
  currentPage: 1,
  totalPages: 1,

  // Compilation state initial
  compilationStatus: 'IDLE',
  compilationJobId: null,
  compilationProgress: 0,
  compilationStage: 'IDLE',
  compiledDocumentVersion: null,
  compilationErrors: [],
  compilationWarnings: [],
  compilationLog: null,
  highlightedLatexLine: null,

  setOriginalPdfUrl: (url) => set({ originalPdfUrl: url, activePreviewTab: url ? 'original' : 'compiled' }),
  setActivePreviewTab: (tab) => set({ activePreviewTab: tab }),
  setConversionConfidence: (conf) => set({ conversionConfidence: conf }),

  setDocument: (document) => {
    const result = LatexGenerator.generate(document);
    set((state) => ({
      document,
      documentVersion: state.documentVersion + 1,
      latexSource: result.latexSource,
      warnings: result.warnings,
      isDirty: false,
      saveStatus: 'Saved',
      lastSavedAt: new Date().toLocaleTimeString(),
    }));
  },

  updateTitle: (title) => {
    const currentDoc = get().document;
    const sanitizedTitle = title.trim() || 'Untitled Document';
    const updatedDoc: DocumentModel = {
      ...currentDoc,
      title: sanitizedTitle,
      metadata: {
        ...currentDoc.metadata,
        updatedAt: new Date().toISOString(),
      },
    };
    const result = LatexGenerator.generate(updatedDoc);
    set((state) => ({
      document: updatedDoc,
      documentVersion: state.documentVersion + 1,
      latexSource: result.latexSource,
      warnings: result.warnings,
      isDirty: true,
      saveStatus: 'Unsaved',
    }));
  },

  onTiptapUpdate: (tiptapJson: any) => {
    set({ isGenerating: true });

    // Step 1: Map Tiptap JSON to Canonical DocumentModel blocks
    const mapResult = TiptapDocumentMapper.map(tiptapJson);

    const currentDoc = get().document;
    const updatedDoc: DocumentModel = {
      ...currentDoc,
      blocks: mapResult.blocks,
      metadata: {
        ...currentDoc.metadata,
        updatedAt: new Date().toISOString(),
      },
    };

    // Step 2: Generate LaTeX from Canonical DocumentModel
    const genResult = LatexGenerator.generate(updatedDoc);
    const allWarnings = Array.from(new Set([...mapResult.warnings, ...genResult.warnings]));

    set((state) => ({
      document: updatedDoc,
      documentVersion: state.documentVersion + 1,
      tiptapJson,
      latexSource: genResult.latexSource,
      warnings: allWarnings,
      isGenerating: false,
      isDirty: true,
      saveStatus: 'Unsaved',
    }));
  },

  setLatexSource: (latexSource) => {
    set((state) => ({
      latexSource,
      documentVersion: state.documentVersion + 1,
      isDirty: true,
      saveStatus: 'Unsaved',
    }));
  },

  setSaveStatus: (saveStatus) => {
    set({
      saveStatus,
      lastSavedAt: saveStatus === 'Saved' ? new Date().toLocaleTimeString() : get().lastSavedAt,
    });
  },

  togglePanel: (panel) => {
    set((state) => {
      const nextPanels = {
        ...state.panels,
        [panel]: !state.panels[panel],
      };
      if (!nextPanels.showRichEditor && !nextPanels.showLatexEditor && !nextPanels.showPdfPreview) {
        return state;
      }
      return { panels: nextPanels };
    });
  },

  setPanelWidths: (panelWidths) => set({ panelWidths }),

  setActiveMobileTab: (activeMobileTab) => set({ activeMobileTab }),

  setZoomLevel: (zoomLevel) => set({ zoomLevel: Math.max(50, Math.min(200, zoomLevel)) }),

  setCurrentPage: (currentPage) => set({ currentPage }),

  setTotalPages: (totalPages) => set({ totalPages: Math.max(1, totalPages) }),

  regenerateLatex: () => {
    const currentDoc = get().document;
    const genResult = LatexGenerator.generate(currentDoc);
    set({
      latexSource: genResult.latexSource,
      warnings: genResult.warnings,
    });
  },

  copyLatexToClipboard: async () => {
    const source = get().latexSource;
    try {
      await navigator.clipboard.writeText(source);
      return true;
    } catch {
      return false;
    }
  },

  downloadTexFile: () => {
    const { document, latexSource } = get();
    const sanitizedTitle = document.title
      .replace(/[^a-zA-Z0-9_-]/g, '-')
      .replace(/-+/g, '-')
      .replace(/^-|-$/g, '') || 'document';

    const filename = `${sanitizedTitle}.tex`;
    const blob = new Blob([latexSource], { type: 'text/plain;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const link = window.document.createElement('a');
    link.href = url;
    link.download = filename;
    window.document.body.appendChild(link);
    link.click();
    window.document.body.removeChild(link);
    URL.revokeObjectURL(url);
  },

  downloadPdfFile: async () => {
    const { document, pdfUrl } = get();
    const sanitizedTitle = document.title
      .replace(/[^a-zA-Z0-9_-]/g, '-')
      .replace(/-+/g, '-')
      .replace(/^-|-$/g, '') || 'document';

    const filename = `${sanitizedTitle}.pdf`;
    const endpoint = pdfUrl || `/api/documents/${document.id}/pdf`;

    try {
      const response = await authFetch(endpoint);
      if (!response.ok) throw new Error('PDF not ready or unavailable');
      const blob = await response.blob();
      const url = URL.createObjectURL(blob);
      const link = window.document.createElement('a');
      link.href = url;
      link.download = filename;
      window.document.body.appendChild(link);
      link.click();
      window.document.body.removeChild(link);
      URL.revokeObjectURL(url);
    } catch (err) {
      console.error('Failed to download PDF:', err);
      throw err;
    }
  },

  saveDocument: async () => {
    set({ saveStatus: 'Saving...' });
    try {
      const currentDoc = get().document;
      await documentPersistenceService.saveDocument(currentDoc);
      set({
        saveStatus: 'Saved',
        isDirty: false,
        lastSavedAt: new Date().toLocaleTimeString(),
      });
    } catch {
      set({ saveStatus: 'Unsaved' });
    }
  },

  setCompilationStatus: (status) => set({ compilationStatus: status }),

  updateCompilationJob: (job) => {
    const { documentVersion, compiledDocumentVersion } = get();
    const jobVersion = job.documentVersion ?? 1;

    // Stale Result & Race Condition Protection:
    // If a job finishes for an older version than already compiled, discard preview overwrite
    const isOutdated = compiledDocumentVersion !== null && jobVersion < compiledDocumentVersion;

    set((state) => {
      const updates: Partial<EditorState> = {
        compilationStatus: job.status,
        compilationJobId: job.jobId,
        compilationProgress: job.progress ?? state.compilationProgress,
        compilationStage: job.stage ?? state.compilationStage,
        compilationErrors: job.errors ?? state.compilationErrors,
        compilationWarnings: job.warnings ?? state.compilationWarnings,
        compilationLog: job.compilerLog !== undefined ? job.compilerLog : state.compilationLog,
      };

      if (job.status === 'COMPLETED' && !isOutdated) {
        updates.compiledDocumentVersion = jobVersion;
        if (job.pdfUrl) {
          // Add timestamp cache-buster for iframe/preview reload
          updates.pdfUrl = `${job.pdfUrl}?v=${jobVersion}&t=${Date.now()}`;
        }
        if (job.pages) {
          updates.totalPages = job.pages;
        }
        updates.compilationErrors = [];
      }

      return updates;
    });
  },

  setHighlightedLatexLine: (line) => set({ highlightedLatexLine: line }),
}));
