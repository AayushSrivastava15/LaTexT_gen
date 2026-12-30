import React, { useState, useRef, useEffect } from 'react';
import { useEditorStore, MobileTab } from '@/app/store/editorStore';
import { RichTextEditor } from './RichTextEditor';
import { MonacoLatexEditor } from '../latex/MonacoLatexEditor';
import { PdfPreview } from '../preview/PdfPreview';
import { 
  FileText, 
  Code, 
  Eye, 
  ChevronLeft, 
  ChevronRight, 
  GripVertical 
} from 'lucide-react';
import { useLatexCompilation } from '@/features/latex/useLatexCompilation';

export const EditorWorkspace: React.FC = () => {
  // Initialize debounced LaTeX compilation pipeline
  const { triggerCompilation } = useLatexCompilation({ debounceMs: 1500, autoCompile: true });
  const handleManualCompile = () => {
    triggerCompilation(useEditorStore.getState().latexSource);
  };

  const { 
    panels, 
    togglePanel, 
    activeMobileTab, 
    setActiveMobileTab,
    panelWidths,
    setPanelWidths
  } = useEditorStore();

  const containerRef = useRef<HTMLDivElement>(null);
  const [isDraggingLeft, setIsDraggingLeft] = useState(false);
  const [isDraggingRight, setIsDraggingRight] = useState(false);

  // Resize handler
  useEffect(() => {
    const handleMouseMove = (e: MouseEvent) => {
      if (!containerRef.current) return;
      const rect = containerRef.current.getBoundingClientRect();
      const totalWidth = rect.width;
      const mouseX = e.clientX - rect.left;
      const percentX = (mouseX / totalWidth) * 100;

      if (isDraggingLeft) {
        // Adjust rich panel width
        const clampedRich = Math.max(20, Math.min(60, percentX));
        const remaining = 100 - clampedRich;
        const currentOtherTotal = panelWidths.latex + panelWidths.preview || 1;
        const ratioLatex = panelWidths.latex / currentOtherTotal;
        const ratioPreview = panelWidths.preview / currentOtherTotal;

        setPanelWidths({
          rich: clampedRich,
          latex: remaining * ratioLatex,
          preview: remaining * ratioPreview,
        });
      } else if (isDraggingRight) {
        // Adjust latex panel width based on mouse pos
        const richWidth = panelWidths.rich;
        const availableFromRich = percentX - richWidth;
        const clampedLatex = Math.max(20, Math.min(60, availableFromRich));
        const preview = Math.max(15, 100 - richWidth - clampedLatex);

        setPanelWidths({
          rich: richWidth,
          latex: clampedLatex,
          preview,
        });
      }
    };

    const handleMouseUp = () => {
      setIsDraggingLeft(false);
      setIsDraggingRight(false);
    };

    if (isDraggingLeft || isDraggingRight) {
      window.addEventListener('mousemove', handleMouseMove);
      window.addEventListener('mouseup', handleMouseUp);
    }

    return () => {
      window.removeEventListener('mousemove', handleMouseMove);
      window.removeEventListener('mouseup', handleMouseUp);
    };
  }, [isDraggingLeft, isDraggingRight, panelWidths, setPanelWidths]);

  // Compute active panel count
  const activeCount = [
    panels.showRichEditor,
    panels.showLatexEditor,
    panels.showPdfPreview,
  ].filter(Boolean).length;

  return (
    <div className="flex-1 flex flex-col h-[calc(100vh-3.5rem)] overflow-hidden bg-slate-100">
      {/* Small Screen / Tablet Switcher Bar */}
      <div className="lg:hidden h-11 bg-white border-b border-slate-200 px-3 flex items-center justify-around shrink-0 select-none">
        <button
          onClick={() => setActiveMobileTab('rich')}
          className={`flex items-center gap-1.5 px-3 py-1.5 text-xs font-semibold rounded-md transition-all ${
            activeMobileTab === 'rich'
              ? 'bg-indigo-50 text-indigo-700 border border-indigo-200'
              : 'text-slate-600 hover:text-slate-900'
          }`}
        >
          <FileText className="h-4 w-4" />
          Document
        </button>

        <button
          onClick={() => setActiveMobileTab('latex')}
          className={`flex items-center gap-1.5 px-3 py-1.5 text-xs font-semibold rounded-md transition-all ${
            activeMobileTab === 'latex'
              ? 'bg-indigo-50 text-indigo-700 border border-indigo-200'
              : 'text-slate-600 hover:text-slate-900'
          }`}
        >
          <Code className="h-4 w-4" />
          LaTeX Code
        </button>

        <button
          onClick={() => setActiveMobileTab('preview')}
          className={`flex items-center gap-1.5 px-3 py-1.5 text-xs font-semibold rounded-md transition-all ${
            activeMobileTab === 'preview'
              ? 'bg-indigo-50 text-indigo-700 border border-indigo-200'
              : 'text-slate-600 hover:text-slate-900'
          }`}
        >
          <Eye className="h-4 w-4" />
          PDF Preview
        </button>
      </div>

      {/* Mobile/Tablet Single Panel View */}
      <div className="lg:hidden flex-1 overflow-hidden">
        {activeMobileTab === 'rich' && <RichTextEditor />}
        {activeMobileTab === 'latex' && <MonacoLatexEditor />}
        {activeMobileTab === 'preview' && <PdfPreview onCompile={handleManualCompile} />}
      </div>

      {/* Desktop 3-Panel Resizable Grid */}
      <div
        ref={containerRef}
        className={`hidden lg:flex flex-1 h-full overflow-hidden ${
          isDraggingLeft || isDraggingRight ? 'select-none cursor-col-resize' : ''
        }`}
      >
        {/* Panel 1: Rich Document Editor */}
        {panels.showRichEditor && (
          <div
            style={{
              width:
                activeCount === 1
                  ? '100%'
                  : `${panelWidths.rich}%`,
            }}
            className="h-full flex flex-col min-w-[280px] overflow-hidden"
          >
            <RichTextEditor />
          </div>
        )}

        {/* Divider 1 */}
        {panels.showRichEditor && (panels.showLatexEditor || panels.showPdfPreview) && (
          <div
            onMouseDown={() => setIsDraggingLeft(true)}
            className="w-1.5 hover:w-2 bg-slate-200 hover:bg-indigo-500 cursor-col-resize transition-all flex items-center justify-center group relative z-10"
            title="Drag to resize Document editor"
          >
            <div className="opacity-0 group-hover:opacity-100 transition-opacity">
              <GripVertical className="h-4 w-4 text-white" />
            </div>
          </div>
        )}

        {/* Panel 2: Monaco LaTeX Editor */}
        {panels.showLatexEditor && (
          <div
            style={{
              width:
                activeCount === 1
                  ? '100%'
                  : !panels.showRichEditor
                  ? `${panelWidths.latex + panelWidths.rich}%`
                  : !panels.showPdfPreview
                  ? `${panelWidths.latex + panelWidths.preview}%`
                  : `${panelWidths.latex}%`,
            }}
            className="h-full flex flex-col min-w-[280px] overflow-hidden"
          >
            <MonacoLatexEditor />
          </div>
        )}

        {/* Divider 2 */}
        {panels.showLatexEditor && panels.showPdfPreview && (
          <div
            onMouseDown={() => setIsDraggingRight(true)}
            className="w-1.5 hover:w-2 bg-slate-300 hover:bg-indigo-500 cursor-col-resize transition-all flex items-center justify-center group relative z-10"
            title="Drag to resize LaTeX & Preview panes"
          >
            <div className="opacity-0 group-hover:opacity-100 transition-opacity">
              <GripVertical className="h-4 w-4 text-white" />
            </div>
          </div>
        )}

        {/* Panel 3: PDF Preview */}
        {panels.showPdfPreview && (
          <div
            style={{
              width:
                activeCount === 1
                  ? '100%'
                  : `${panelWidths.preview}%`,
            }}
            className="h-full flex flex-col min-w-[280px] overflow-hidden"
          >
            <PdfPreview onCompile={handleManualCompile} />
          </div>
        )}
      </div>
    </div>
  );
};
