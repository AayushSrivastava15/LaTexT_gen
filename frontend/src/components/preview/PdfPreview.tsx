import React, { useRef, useState, useEffect } from 'react';
import { 
  FileCode, 
  AlertTriangle, 
  Loader2, 
  ChevronDown, 
  ChevronUp, 
  ExternalLink,
  RotateCcw
} from 'lucide-react';
import { useEditorStore } from '@/app/store/editorStore';
import { usePdfDocument } from './usePdfDocument';
import { PdfToolbar } from './PdfToolbar';
import { PdfRenderer } from './PdfRenderer';
import { PreviewVisualEditor } from './PreviewVisualEditor';

export interface PdfPreviewProps {
  pdfUrl?: string | null;
  onDownload?: () => void;
  onOpenLatexLine?: (line: number) => void;
  onCompile?: () => void;
}

export const PdfPreview: React.FC<PdfPreviewProps> = ({
  pdfUrl: propPdfUrl,
  onDownload: propOnDownload,
  onOpenLatexLine: propOnOpenLatexLine,
  onCompile: propOnCompile,
}) => {
  const { 
    pdfUrl: storePdfUrl, 
    originalPdfUrl,
    activePreviewTab,
    setActivePreviewTab,
    zoomLevel, 
    setZoomLevel, 
    currentPage, 
    setCurrentPage, 
    totalPages,
    setTotalPages,
    latexSource,
    documentVersion,
    compilationStatus,
    compilationProgress,
    compilationStage,
    compiledDocumentVersion,
    compilationErrors,
    compilationWarnings,
    compilationLog,
    setHighlightedLatexLine,
    downloadPdfFile
  } = useEditorStore();

  const containerRef = useRef<HTMLDivElement>(null);
  const flushPreviewEditsRef = useRef<(() => void) | null>(null);
  const [isFullscreen, setIsFullscreen] = useState(false);
  const [showLogDetails, setShowLogDetails] = useState(false);
  const [isEditMode, setIsEditMode] = useState(false);

  const registerFlush = React.useCallback((fn: (() => void) | null) => {
    flushPreviewEditsRef.current = fn;
  }, []);

  // Determine active PDF URL
  const activePdfUrl = activePreviewTab === 'original' && originalPdfUrl
    ? originalPdfUrl
    : (propPdfUrl !== undefined ? propPdfUrl : storePdfUrl);

  // Load PDF with custom hook
  const { pdfDoc, numPages, isLoading: isPdfLoading, error: pdfLoadError } = usePdfDocument(activePdfUrl);

  // Sync total pages to store
  useEffect(() => {
    if (numPages > 0) {
      setTotalPages(numPages);
    }
  }, [numPages, setTotalPages]);

  // Handle Fullscreen Toggle
  const toggleFullscreen = () => {
    if (!containerRef.current) return;
    if (!document.fullscreenElement) {
      containerRef.current.requestFullscreen?.().catch(() => {});
      setIsFullscreen(true);
    } else {
      document.exitFullscreen?.().catch(() => {});
      setIsFullscreen(false);
    }
  };

  useEffect(() => {
    const handleFullscreenChange = () => {
      setIsFullscreen(!!document.fullscreenElement);
    };
    document.addEventListener('fullscreenchange', handleFullscreenChange);
    return () => document.removeEventListener('fullscreenchange', handleFullscreenChange);
  }, []);

  const handleZoomIn = () => setZoomLevel(Math.min(300, zoomLevel + 10));
  const handleZoomOut = () => setZoomLevel(Math.max(30, zoomLevel - 10));
  const handleFitWidth = () => setZoomLevel(100);
  const handleFitPage = () => setZoomLevel(85);

  const handleDownload = propOnDownload || (() => {
    downloadPdfFile().catch(() => {});
  });

  const handleJumpToLine = (line: number) => {
    if (propOnOpenLatexLine) {
      propOnOpenLatexLine(line);
    } else {
      setHighlightedLatexLine(line);
    }
  };

  const isCompiling = ['QUEUED', 'PREPARING', 'COMPILING', 'PROCESSING_OUTPUT', 'UPLOADING'].includes(compilationStatus);
  const isFailed = compilationStatus === 'FAILED';
  const hasNoContent = !latexSource || !latexSource.trim();
  const canEditInPreview = activePreviewTab !== 'original';

  const handleToggleEditMode = () => {
    if (isEditMode) {
      flushPreviewEditsRef.current?.();
      setIsEditMode(false);
    } else {
      if (activePreviewTab === 'original') {
        setActivePreviewTab('compiled');
      }
      setIsEditMode(true);
    }
  };

  const handleCompileClick = () => {
    flushPreviewEditsRef.current?.();
    if (isEditMode) {
      setIsEditMode(false);
    }
    setTimeout(() => {
      propOnCompile?.();
    }, 0);
  };

  return (
    <div 
      ref={containerRef} 
      className="flex flex-col h-full bg-slate-200/90 overflow-hidden select-none"
    >
      {/* Comparison View Sub-header if original uploaded PDF exists */}
      {originalPdfUrl && (
        <div className="h-8 bg-slate-900 border-b border-slate-700/80 px-3 flex items-center justify-between text-xs text-slate-300 shrink-0">
          <div className="flex items-center gap-2">
            <span className="text-[11px] font-medium text-slate-400">Preview:</span>
            <div className="flex bg-slate-800 rounded-md p-0.5 border border-slate-700">
              <button
                onClick={() => setActivePreviewTab('original')}
                className={`px-2.5 py-0.5 rounded text-[11px] font-medium transition-colors ${
                  activePreviewTab === 'original'
                    ? 'bg-indigo-600 text-white shadow-xs'
                    : 'text-slate-400 hover:text-slate-200'
                }`}
              >
                Original PDF
              </button>
              <button
                onClick={() => setActivePreviewTab('compiled')}
                className={`px-2.5 py-0.5 rounded text-[11px] font-medium transition-colors ${
                  activePreviewTab === 'compiled'
                    ? 'bg-indigo-600 text-white shadow-xs'
                    : 'text-slate-400 hover:text-slate-200'
                }`}
              >
                Generated Preview
              </button>
            </div>
          </div>
          {activePreviewTab === 'original' && (
            <span className="text-[10px] font-mono text-emerald-400 flex items-center gap-1">
              <span className="h-1.5 w-1.5 rounded-full bg-emerald-400" />
              Original Document
            </span>
          )}
        </div>
      )}

      {/* PDF Viewer Control Bar */}
      <PdfToolbar
        currentPage={currentPage}
        totalPages={totalPages}
        zoomLevel={zoomLevel}
        isFullscreen={isFullscreen}
        hasPdf={!!activePdfUrl && !!pdfDoc}
        isEditMode={isEditMode && canEditInPreview}
        isCompiling={isCompiling}
        onToggleEditMode={canEditInPreview ? handleToggleEditMode : undefined}
        onCompile={propOnCompile ? handleCompileClick : undefined}
        onPageChange={setCurrentPage}
        onZoomIn={handleZoomIn}
        onZoomOut={handleZoomOut}
        onFitWidth={handleFitWidth}
        onFitPage={handleFitPage}
        onDownload={handleDownload}
        onPrint={() => window.print()}
        onToggleFullscreen={toggleFullscreen}
      />

      {/* In-Flight Compilation Notice Strip */}
      {isCompiling && (
        <div className="bg-indigo-950/90 border-b border-indigo-800/80 px-3 py-1 flex items-center justify-between text-xs text-indigo-200 z-10 shrink-0">
          <div className="flex items-center gap-2">
            <Loader2 className="h-3.5 w-3.5 animate-spin text-indigo-400" />
            <span className="font-medium text-[11px]">
              {compilationStatus === 'QUEUED' ? 'Preparing preview...' : 'Compiling LaTeX...'}
            </span>
            <span className="text-[10px] text-indigo-300 font-mono">
              ({compilationStage} - {compilationProgress}%)
            </span>
          </div>
          <div className="w-24 bg-indigo-900/60 rounded-full h-1.5 overflow-hidden">
            <div 
              className="bg-indigo-400 h-full transition-all duration-300 rounded-full"
              style={{ width: `${Math.max(10, compilationProgress)}%` }}
            />
          </div>
        </div>
      )}

      {/* Compilation Error Floating Banner when previous PDF is still visible */}
      {isFailed && pdfDoc && (
        <div className="bg-rose-950/90 border-b border-rose-800/80 px-3 py-1.5 flex items-center justify-between text-xs text-rose-200 z-10 shrink-0">
          <div className="flex items-center gap-2">
            <AlertTriangle className="h-4 w-4 text-rose-400 shrink-0" />
            <span className="font-medium text-[11px]">
              Compilation failed — showing previous preview
            </span>
            {compilationErrors[0] && (
              <span className="text-[10px] text-rose-300 font-mono truncate max-w-xs">
                ({compilationErrors[0].message})
              </span>
            )}
          </div>
          {compilationErrors[0]?.line && (
            <button
              onClick={() => handleJumpToLine(compilationErrors[0].line!)}
              className="flex items-center gap-1 text-[11px] text-rose-200 hover:text-white bg-rose-900/70 hover:bg-rose-800 px-2 py-0.5 rounded transition-colors"
            >
              <ExternalLink className="h-3 w-3" />
              <span>Line {compilationErrors[0].line}</span>
            </button>
          )}
        </div>
      )}

      {/* PDF Viewport Content Area */}
      {isEditMode && canEditInPreview ? (
        <PreviewVisualEditor
          zoomLevel={zoomLevel}
          onRegisterFlush={registerFlush}
        />
      ) : hasNoContent ? (
        /* Empty State */
        <div className="flex-1 overflow-auto p-6 flex justify-center items-center">
          <div className="bg-white rounded-lg shadow-paper-lg p-10 max-w-sm w-full text-center border border-slate-300/80 space-y-3">
            <div className="h-12 w-12 rounded-xl bg-slate-100 text-slate-500 mx-auto flex items-center justify-center">
              <FileCode className="h-6 w-6" />
            </div>
            <h3 className="font-semibold text-slate-900 text-sm">Start writing to generate a PDF</h3>
            <p className="text-xs text-slate-500">
              Type in the rich visual editor on the left to see live LaTeX and compiled PDF preview here.
            </p>
          </div>
        </div>
      ) : isFailed && !pdfDoc ? (
        /* Full Error State (when no previous valid PDF exists) */
        <div className="flex-1 overflow-auto p-6 flex justify-center items-start">
          <div className="bg-white rounded-xl shadow-paper-lg border border-rose-200 max-w-lg w-full overflow-hidden animate-in fade-in zoom-in-95 duration-150">
            <div className="bg-rose-50 border-b border-rose-200 px-4 py-3 flex items-center justify-between">
              <div className="flex items-center gap-2">
                <AlertTriangle className="h-5 w-5 text-rose-600" />
                <h3 className="font-semibold text-rose-900 text-sm">Compilation Failed</h3>
              </div>
              <span className="text-[11px] font-mono text-rose-700 bg-rose-100 px-2 py-0.5 rounded-full border border-rose-300/60">
                XeLaTeX Error
              </span>
            </div>

            <div className="p-4 space-y-3">
              <p className="text-xs text-slate-600">
                The compiler encountered errors in the generated LaTeX source:
              </p>

              <div className="space-y-2">
                {compilationErrors.map((err, idx) => (
                  <div 
                    key={idx}
                    className="p-3 rounded-lg bg-slate-50 border border-slate-200 flex items-start justify-between gap-3 text-xs"
                  >
                    <div className="space-y-1">
                      <div className="flex items-center gap-2">
                        {err.line && (
                          <span className="px-1.5 py-0.5 bg-rose-100 text-rose-700 font-mono font-semibold rounded text-[11px]">
                            Line {err.line}
                          </span>
                        )}
                        <span className="font-medium text-slate-800">{err.message}</span>
                      </div>
                      {err.rawSnippet && (
                        <code className="block font-mono text-[11px] text-slate-500 bg-white p-1 rounded border border-slate-200 truncate max-w-xs">
                          {err.rawSnippet}
                        </code>
                      )}
                    </div>

                    {err.line && (
                      <button
                        onClick={() => handleJumpToLine(err.line!)}
                        className="shrink-0 flex items-center gap-1 text-xs text-indigo-600 hover:text-indigo-800 font-medium bg-indigo-50 hover:bg-indigo-100 px-2.5 py-1 rounded transition-colors"
                      >
                        <ExternalLink className="h-3 w-3" />
                        <span>Jump to Line</span>
                      </button>
                    )}
                  </div>
                ))}
              </div>

              {/* Collapsible Detailed TeX Log */}
              {compilationLog && (
                <div className="pt-2 border-t border-slate-200">
                  <button
                    onClick={() => setShowLogDetails(!showLogDetails)}
                    className="flex items-center gap-1 text-xs font-medium text-slate-600 hover:text-slate-900"
                  >
                    {showLogDetails ? <ChevronUp className="h-3.5 w-3.5" /> : <ChevronDown className="h-3.5 w-3.5" />}
                    <span>{showLogDetails ? 'Hide Detailed Log' : 'View Detailed Log'}</span>
                  </button>

                  {showLogDetails && (
                    <div className="mt-2 bg-zinc-950 text-zinc-300 p-3 rounded-lg font-mono text-[11px] max-h-48 overflow-y-auto leading-relaxed border border-zinc-800 whitespace-pre-wrap select-text">
                      {compilationLog.length > 3000 ? compilationLog.substring(0, 3000) + '\n...[Log Truncated]' : compilationLog}
                    </div>
                  )}
                </div>
              )}
            </div>
          </div>
        </div>
      ) : pdfDoc ? (
        /* Genuine PDF Rendered View */
        <PdfRenderer
          pdfDoc={pdfDoc}
          currentPage={currentPage}
          zoomLevel={zoomLevel}
        />
      ) : isPdfLoading || isCompiling ? (
        /* Initial Loading / Preparing State */
        <div className="flex-1 overflow-auto p-6 flex justify-center items-center">
          <div className="bg-white rounded-lg shadow-paper-lg p-10 max-w-sm w-full text-center border border-slate-300/80 space-y-4">
            <div className="h-12 w-12 rounded-xl bg-indigo-50 text-indigo-600 mx-auto flex items-center justify-center">
              <Loader2 className="h-6 w-6 animate-spin text-indigo-600" />
            </div>

            <div className="space-y-1.5">
              <h3 className="font-semibold text-slate-900 text-sm">
                Preparing preview...
              </h3>
              <p className="text-xs text-slate-500 leading-relaxed">
                Compiling document to PDF using isolated XeLaTeX sandbox.
              </p>
            </div>
          </div>
        </div>
      ) : (
        /* Fallback State */
        <div className="flex-1 overflow-auto p-6 flex justify-center items-center">
          <div className="bg-white rounded-lg shadow-paper-lg p-10 max-w-sm w-full text-center border border-slate-300/80 space-y-3">
            <p className="text-xs text-slate-500">
              No preview available. Make an edit to compile.
            </p>
          </div>
        </div>
      )}

      {/* Bottom Version Status Bar */}
      <div className="h-6 bg-slate-900 border-t border-slate-800 px-3 flex items-center justify-between gap-2 text-[10px] text-slate-400 font-mono shrink-0 whitespace-nowrap overflow-hidden">
        <div className="flex items-center gap-2 min-w-0 truncate">
          {isEditMode && canEditInPreview ? (
            <span className="flex items-center gap-1.5 text-emerald-400">
              <span className="h-1.5 w-1.5 rounded-full bg-emerald-400 animate-pulse" />
              <span>Direct Edit Mode · Live LaTeX Sync</span>
            </span>
          ) : compiledDocumentVersion !== null ? (
            documentVersion > compiledDocumentVersion ? (
              <span className="flex items-center gap-1.5 text-amber-400">
                <span className="h-1.5 w-1.5 rounded-full bg-amber-400 animate-pulse" />
                <span>Preview generated from v{compiledDocumentVersion} (Updating to v{documentVersion}...)</span>
              </span>
            ) : (
              <span className="flex items-center gap-1.5 text-emerald-400">
                <span className="h-1.5 w-1.5 rounded-full bg-emerald-400" />
                <span>Preview generated from version {compiledDocumentVersion}</span>
              </span>
            )
          ) : (
            <span>PDF Preview</span>
          )}
        </div>
        <div className="flex items-center gap-2 text-slate-500">
          <span>XeLaTeX Sandbox</span>
        </div>
      </div>
    </div>
  );
};
