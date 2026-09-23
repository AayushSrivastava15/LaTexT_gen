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
  Download 
} from 'lucide-react';
import { Tooltip } from '@/components/ui/Tooltip';

export interface PdfToolbarProps {
  currentPage: number;
  totalPages: number;
  zoomLevel: number;
  isFullscreen: boolean;
  hasPdf: boolean;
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
    <div className="h-10 bg-slate-800 text-slate-200 px-3 flex items-center justify-between shrink-0 shadow-xs z-10 select-none">
      {/* Left: Page Navigation */}
      <div className="flex items-center gap-1">
        <Tooltip content="Previous Page">
          <button
            onClick={() => onPageChange(Math.max(1, currentPage - 1))}
            disabled={currentPage <= 1 || !hasPdf}
            className="p-1 rounded hover:bg-slate-700 disabled:opacity-40 disabled:hover:bg-transparent transition-colors text-slate-300"
            aria-label="Previous Page"
          >
            <ChevronLeft className="h-4 w-4" />
          </button>
        </Tooltip>

        <span className="text-xs text-slate-300 font-medium px-2 py-0.5 bg-slate-900/60 rounded font-mono">
          Page {currentPage} of {safeTotalPages}
        </span>

        <Tooltip content="Next Page">
          <button
            onClick={() => onPageChange(Math.min(safeTotalPages, currentPage + 1))}
            disabled={currentPage >= safeTotalPages || !hasPdf}
            className="p-1 rounded hover:bg-slate-700 disabled:opacity-40 disabled:hover:bg-transparent transition-colors text-slate-300"
            aria-label="Next Page"
          >
            <ChevronRight className="h-4 w-4" />
          </button>
        </Tooltip>
      </div>

      {/* Center: Zoom Controls & Presets */}
      <div className="flex items-center gap-1.5">
        <Tooltip content="Zoom Out (-10%)">
          <button
            onClick={onZoomOut}
            disabled={zoomLevel <= 30}
            className="p-1 rounded hover:bg-slate-700 disabled:opacity-40 transition-colors text-slate-300"
            aria-label="Zoom Out"
          >
            <ZoomOut className="h-4 w-4" />
          </button>
        </Tooltip>

        <span className="text-xs font-mono text-slate-200 min-w-[42px] text-center font-medium">
          {zoomLevel}%
        </span>

        <Tooltip content="Zoom In (+10%)">
          <button
            onClick={onZoomIn}
            disabled={zoomLevel >= 300}
            className="p-1 rounded hover:bg-slate-700 disabled:opacity-40 transition-colors text-slate-300"
            aria-label="Zoom In"
          >
            <ZoomIn className="h-4 w-4" />
          </button>
        </Tooltip>

        <div className="h-3.5 w-px bg-slate-700 mx-1" />

        <Tooltip content="Fit to Width">
          <button
            onClick={onFitWidth}
            className="px-2 py-0.5 text-xs rounded hover:bg-slate-700 transition-colors text-slate-300 flex items-center gap-1"
          >
            <Scaling className="h-3 w-3" />
            <span className="hidden sm:inline">Fit Width</span>
          </button>
        </Tooltip>

        <Tooltip content="Fit to Page">
          <button
            onClick={onFitPage}
            className="px-2 py-0.5 text-xs rounded hover:bg-slate-700 transition-colors text-slate-300"
          >
            Fit Page
          </button>
        </Tooltip>
      </div>

      {/* Right: Actions */}
      <div className="flex items-center gap-1">
        {onDownload && hasPdf && (
          <Tooltip content="Download Compiled PDF">
            <button
              onClick={onDownload}
              className="p-1.5 rounded hover:bg-slate-700 transition-colors text-slate-300"
              aria-label="Download PDF"
            >
              <Download className="h-4 w-4" />
            </button>
          </Tooltip>
        )}

        {onPrint && (
          <Tooltip content="Print Preview">
            <button
              onClick={onPrint}
              disabled={!hasPdf}
              className="p-1.5 rounded hover:bg-slate-700 disabled:opacity-40 transition-colors text-slate-300"
              aria-label="Print Preview"
            >
              <Printer className="h-4 w-4" />
            </button>
          </Tooltip>
        )}

        {onToggleFullscreen && (
          <Tooltip content={isFullscreen ? 'Exit Fullscreen' : 'Fullscreen Preview'}>
            <button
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
