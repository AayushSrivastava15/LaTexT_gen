import React from 'react';
import {
  ZoomIn,
  ZoomOut,
  Maximize,
  Minimize,
  ChevronLeft,
  ChevronRight,
  Printer,
  Scaling,
  Download,
  Pencil,
  Eye,
  Play,
  Loader2,
} from 'lucide-react';
import { Tooltip } from '@/components/ui/Tooltip';

export interface PdfToolbarProps {
  currentPage: number;
  totalPages: number;
  zoomLevel: number;
  isFullscreen: boolean;
  hasPdf: boolean;
  isEditMode?: boolean;
  isCompiling?: boolean;
  onToggleEditMode?: () => void;
  onCompile?: () => void;
  onPageChange: (page: number) => void;
  onZoomIn: () => void;
  onZoomOut: () => void;
  onFitWidth: () => void;
  onFitPage: () => void;
  onDownload?: () => void;
  onPrint?: () => void;
  onToggleFullscreen?: () => void;
}

export const PdfToolbar: React.FC<PdfToolbarProps> = ({
  currentPage,
  totalPages,
  zoomLevel,
  isFullscreen,
  hasPdf,
  isEditMode = false,
  isCompiling = false,
  onToggleEditMode,
  onCompile,
  onPageChange,
  onZoomIn,
  onZoomOut,
  onFitWidth,
  onFitPage,
  onDownload,
  onPrint,
  onToggleFullscreen,
}) => {
  const safeTotalPages = Math.max(1, totalPages);

  return (
    <div className="h-10 bg-slate-800 text-slate-200 px-2.5 flex items-center justify-between gap-2 shrink-0 shadow-xs z-10 select-none whitespace-nowrap overflow-hidden">
      {/* Left: Edit Toggle, Compile Action & Page Navigation */}
      <div className="flex items-center gap-1.5 shrink-0">
        {onToggleEditMode && (
          <Tooltip
            content={isEditMode ? 'Switch to PDF View' : 'Edit Directly in Preview'}
            description={
              isEditMode
                ? 'View the compiled read-only PDF output'
                : 'Edit formatted text directly on the preview sheet with live LaTeX sync'
            }
          >
            <button
              type="button"
              onClick={onToggleEditMode}
              className={`px-2.5 py-1 rounded-md text-[11px] font-semibold flex items-center gap-1.5 transition-colors whitespace-nowrap ${
                isEditMode
                  ? 'bg-emerald-600 hover:bg-emerald-500 text-white'
                  : 'bg-slate-700 hover:bg-slate-600 text-slate-100'
              }`}
              aria-label={isEditMode ? 'Switch to PDF View' : 'Edit in Preview'}
            >
              {isEditMode ? (
                <>
                  <Eye className="h-3.5 w-3.5" />
                  <span>PDF View</span>
                </>
              ) : (
                <>
                  <Pencil className="h-3.5 w-3.5" />
                  <span>Edit</span>
                </>
              )}
            </button>
          </Tooltip>
        )}

        {onCompile && (
          <Tooltip
            content={isEditMode ? 'Compile & View PDF' : 'Recompile PDF'}
            description="Flush latest edits and compile the updated LaTeX into a fresh PDF"
          >
            <button
              type="button"
              onClick={onCompile}
              disabled={isCompiling}
              className="px-2.5 py-1 rounded-md text-[11px] font-semibold bg-indigo-600 hover:bg-indigo-500 disabled:opacity-60 text-white flex items-center gap-1 transition-colors whitespace-nowrap"
              aria-label="Compile PDF"
            >
              {isCompiling ? (
                <Loader2 className="h-3.5 w-3.5 animate-spin" />
              ) : (
                <Play className="h-3 w-3 fill-current" />
              )}
              <span className="hidden sm:inline">{isEditMode ? 'Compile PDF' : 'Compile'}</span>
            </button>
          </Tooltip>
        )}

        {!isEditMode && (
          <>
            <div className="h-3.5 w-px bg-slate-700 mx-0.5 hidden md:block shrink-0" />
            <Tooltip content="Previous Page" description="Go to the previous PDF page">
              <button
                type="button"
                onClick={() => onPageChange(Math.max(1, currentPage - 1))}
                disabled={currentPage <= 1 || !hasPdf}
                className="p-1 rounded hover:bg-slate-700 disabled:opacity-35 transition-colors text-slate-300 shrink-0"
                aria-label="Previous Page"
              >
                <ChevronLeft className="h-4 w-4" />
              </button>
            </Tooltip>

            <span className="text-[11px] text-slate-300 font-medium px-1.5 py-0.5 bg-slate-900/60 rounded font-mono shrink-0">
              {currentPage}/{safeTotalPages}
            </span>

            <Tooltip content="Next Page" description="Go to the next PDF page">
              <button
                type="button"
                onClick={() => onPageChange(Math.min(safeTotalPages, currentPage + 1))}
                disabled={currentPage >= safeTotalPages || !hasPdf}
                className="p-1 rounded hover:bg-slate-700 disabled:opacity-35 transition-colors text-slate-300 shrink-0"
                aria-label="Next Page"
              >
                <ChevronRight className="h-4 w-4" />
              </button>
            </Tooltip>
          </>
        )}
      </div>

      {/* Center: Zoom Controls & Presets */}
      <div className="flex items-center gap-1 shrink-0">
        <Tooltip content="Zoom Out" description="Decrease preview zoom by 10%">
          <button
            type="button"
            onClick={onZoomOut}
            disabled={zoomLevel <= 30}
            className="p-1 rounded hover:bg-slate-700 disabled:opacity-35 transition-colors text-slate-300"
            aria-label="Zoom Out"
          >
            <ZoomOut className="h-4 w-4" />
          </button>
        </Tooltip>

        <span className="text-[11px] font-mono text-slate-200 min-w-[38px] text-center font-medium">
          {zoomLevel}%
        </span>

        <Tooltip content="Zoom In" description="Increase preview zoom by 10%">
          <button
            type="button"
            onClick={onZoomIn}
            disabled={zoomLevel >= 300}
            className="p-1 rounded hover:bg-slate-700 disabled:opacity-35 transition-colors text-slate-300"
            aria-label="Zoom In"
          >
            <ZoomIn className="h-4 w-4" />
          </button>
        </Tooltip>

        <div className="h-3.5 w-px bg-slate-700 mx-1 hidden xl:block" />

        <Tooltip content="Fit Width" description="Reset preview zoom to 100% width">
          <button
            type="button"
            onClick={onFitWidth}
            className="px-2 py-0.5 text-[11px] rounded hover:bg-slate-700 transition-colors text-slate-300 hidden xl:flex items-center gap-1"
          >
            <Scaling className="h-3 w-3" />
            <span>Fit Width</span>
          </button>
        </Tooltip>

        <Tooltip content="Fit Page" description="Scale preview to fit full page vertically">
          <button
            type="button"
            onClick={onFitPage}
            className="px-2 py-0.5 text-[11px] rounded hover:bg-slate-700 transition-colors text-slate-300 hidden xl:inline"
          >
            Fit Page
          </button>
        </Tooltip>
      </div>

      {/* Right: Actions */}
      <div className="flex items-center gap-0.5 shrink-0">
        {onDownload && hasPdf && !isEditMode && (
          <Tooltip content="Download PDF" description="Save the compiled PDF file locally">
            <button
              type="button"
              onClick={onDownload}
              className="p-1.5 rounded hover:bg-slate-700 transition-colors text-slate-300"
              aria-label="Download PDF"
            >
              <Download className="h-4 w-4" />
            </button>
          </Tooltip>
        )}

        {onPrint && !isEditMode && (
          <Tooltip content="Print Preview" description="Send the document preview to your printer">
            <button
              type="button"
              onClick={onPrint}
              disabled={!hasPdf}
              className="p-1.5 rounded hover:bg-slate-700 disabled:opacity-35 transition-colors text-slate-300"
              aria-label="Print Preview"
            >
              <Printer className="h-4 w-4" />
            </button>
          </Tooltip>
        )}

        {onToggleFullscreen && (
          <Tooltip
            content={isFullscreen ? 'Exit Fullscreen' : 'Fullscreen'}
            description={isFullscreen ? 'Return to workspace view' : 'Expand preview pane to fullscreen'}
          >
            <button
              type="button"
              onClick={onToggleFullscreen}
              className="p-1.5 rounded hover:bg-slate-700 transition-colors text-slate-300"
              aria-label={isFullscreen ? 'Exit Fullscreen' : 'Fullscreen Preview'}
            >
              {isFullscreen ? <Minimize className="h-4 w-4" /> : <Maximize className="h-4 w-4" />}
            </button>
          </Tooltip>
        )}
      </div>
    </div>
  );
};
