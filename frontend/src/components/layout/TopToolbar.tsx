import React, { useState } from 'react';
import { 
  FileText, 
  Code, 
  Eye, 
  Download, 
  Settings, 
  Check, 
  Loader2, 
  ChevronDown, 
  ChevronLeft
} from 'lucide-react';
import { useEditorStore } from '@/app/store/editorStore';
import { Button } from '@/components/ui/Button';
import { Tooltip } from '@/components/ui/Tooltip';
import { Badge } from '@/components/ui/Badge';
import { useToast } from '@/components/ui/Toast';
import { Link } from 'react-router-dom';

interface TopToolbarProps {
  onOpenSettings?: () => void;
}

export const TopToolbar: React.FC<TopToolbarProps> = ({ onOpenSettings }) => {
  const { 
    document, 
    updateTitle, 
    saveStatus, 
    saveDocument, 
    panels, 
    togglePanel, 
    downloadTexFile,
    downloadPdfFile,
    compilationStatus,
    compiledDocumentVersion,
    compilationErrors
  } = useEditorStore();

  const { success, info, error } = useToast();
  const [isEditingTitle, setIsEditingTitle] = useState(false);
  const [titleInput, setTitleInput] = useState(document.title);
  const [showExportMenu, setShowExportMenu] = useState(false);

  const handleTitleSubmit = () => {
    setIsEditingTitle(false);
    const trimmed = titleInput.trim();
    if (trimmed && trimmed !== document.title) {
      updateTitle(trimmed);
      success('Title updated', trimmed);
    } else {
      setTitleInput(document.title);
    }
  };

  const handleExportLatex = () => {
    downloadTexFile();
    setShowExportMenu(false);
    success('LaTeX Exported', `Downloaded ${document.title}.tex`);
  };

  const handleExportPdf = async () => {
    setShowExportMenu(false);
    try {
      await downloadPdfFile();
      success('PDF Exported', `Downloaded ${document.title}.pdf`);
    } catch (err: any) {
      error('PDF Download Failed', 'Please ensure document is compiled successfully before downloading.');
    }
  };

  const handleExportDocx = () => {
    setShowExportMenu(false);
    info('DOCX Export', 'DOCX generation service is scheduled for a future phase.');
  };

  return (
    <header className="h-14 border-b border-slate-200 bg-white px-4 flex items-center justify-between select-none shrink-0 z-20">
      {/* Left: Back, Editable Title & Save Status */}
      <div className="flex items-center gap-3 min-w-0">
        <Link to="/dashboard">
          <Button variant="ghost" size="icon" className="h-8 w-8 text-slate-500 hover:text-slate-900">
            <Tooltip content="Back to Dashboard">
              <ChevronLeft className="h-5 w-5" />
            </Tooltip>
          </Button>
        </Link>

        <div className="h-4 w-px bg-slate-200" />

        <div className="flex items-center gap-2">
          {isEditingTitle ? (
            <input
              type="text"
              value={titleInput}
              onChange={(e) => setTitleInput(e.target.value)}
              onBlur={handleTitleSubmit}
              onKeyDown={(e) => {
                if (e.key === 'Enter') handleTitleSubmit();
                if (e.key === 'Escape') {
                  setTitleInput(document.title);
                  setIsEditingTitle(false);
                }
              }}
              autoFocus
              className="h-7 px-2 font-semibold text-sm text-slate-900 border border-indigo-500 rounded bg-white focus:outline-none focus:ring-1 focus:ring-indigo-500"
            />
          ) : (
            <div className="group/title flex items-center gap-1.5">
              <h1
                onClick={() => {
                  setTitleInput(document.title);
                  setIsEditingTitle(true);
                }}
                className="text-sm font-semibold text-slate-900 truncate max-w-xs md:max-w-md px-1.5 py-1 -mx-1.5 rounded hover:bg-slate-100 cursor-text transition-colors"
                title="Click to rename"
              >
                {document.title}
              </h1>
              <span className="text-[10px] text-slate-400 opacity-0 group-hover/title:opacity-100 transition-opacity">
                (Click to edit)
              </span>
            </div>
          )}

          {/* Save Status Badge */}
          <div className="hidden sm:flex items-center gap-1.5 pl-1">
            {saveStatus === 'Saving...' ? (
              <span className="flex items-center text-xs text-amber-600 font-medium gap-1">
                <Loader2 className="h-3 w-3 animate-spin" />
                Saving...
              </span>
            ) : saveStatus === 'Saved' ? (
              <span className="flex items-center text-xs text-slate-400 font-medium gap-1">
                <Check className="h-3 w-3 text-emerald-600" />
                Saved
              </span>
            ) : (
              <button
                onClick={() => saveDocument()}
                className="text-xs text-indigo-600 font-medium hover:underline"
              >
                Unsaved (Save)
              </button>
            )}

            <span className="text-slate-300">•</span>

            {/* Compilation Pipeline Status Pill */}
            {['QUEUED', 'PREPARING', 'COMPILING', 'PROCESSING_OUTPUT', 'UPLOADING'].includes(compilationStatus) ? (
              <span className="flex items-center text-[11px] text-indigo-600 font-medium gap-1 font-mono">
                <span className="h-2 w-2 rounded-full bg-indigo-500 animate-pulse" />
                Compiling...
              </span>
            ) : compilationStatus === 'FAILED' ? (
              <span className="flex items-center text-[11px] text-rose-600 font-medium gap-1 font-mono">
                <span className="h-2 w-2 rounded-full bg-rose-500" />
                Compile Error
              </span>
            ) : compilationStatus === 'COMPLETED' ? (
              <span className="flex items-center text-[11px] text-emerald-600 font-medium gap-1 font-mono">
                <span className="h-2 w-2 rounded-full bg-emerald-500" />
                Preview Ready {compiledDocumentVersion ? `(v${compiledDocumentVersion})` : ''}
              </span>
            ) : (
              <span className="text-[11px] text-slate-400 font-mono">Preview Ready</span>
            )}
          </div>
        </div>
      </div>

      {/* Center: History Controls & Panel View Toggles */}
      <div className="hidden lg:flex items-center gap-1 bg-slate-100 p-1 rounded-lg border border-slate-200/80">
        <Tooltip content="Toggle Rich Editor">
          <button
            onClick={() => togglePanel('showRichEditor')}
            className={`flex items-center gap-1.5 px-2.5 py-1 text-xs font-medium rounded-md transition-all ${
              panels.showRichEditor
                ? 'bg-white text-slate-900 shadow-xs border border-slate-200/60'
                : 'text-slate-500 hover:text-slate-900 hover:bg-slate-200/50'
            }`}
          >
            <FileText className="h-3.5 w-3.5" />
            <span>Document</span>
          </button>
        </Tooltip>

        <Tooltip content="Toggle Generated LaTeX">
          <button
            onClick={() => togglePanel('showLatexEditor')}
            className={`flex items-center gap-1.5 px-2.5 py-1 text-xs font-medium rounded-md transition-all ${
              panels.showLatexEditor
                ? 'bg-white text-slate-900 shadow-xs border border-slate-200/60'
                : 'text-slate-500 hover:text-slate-900 hover:bg-slate-200/50'
            }`}
          >
            <Code className="h-3.5 w-3.5" />
            <span>LaTeX</span>
          </button>
        </Tooltip>

        <Tooltip content="Toggle PDF Preview">
          <button
            onClick={() => togglePanel('showPdfPreview')}
            className={`flex items-center gap-1.5 px-2.5 py-1 text-xs font-medium rounded-md transition-all ${
              panels.showPdfPreview
                ? 'bg-white text-slate-900 shadow-xs border border-slate-200/60'
                : 'text-slate-500 hover:text-slate-900 hover:bg-slate-200/50'
            }`}
          >
            <Eye className="h-3.5 w-3.5" />
            <span>Preview</span>
          </button>
        </Tooltip>
      </div>

      {/* Right: Actions, Export Dropdown, Settings, Profile */}
      <div className="flex items-center gap-2">
        {/* Document Settings */}
        <Tooltip content="Document Settings">
          <Button
            variant="ghost"
            size="icon"
            onClick={onOpenSettings}
            className="h-8 w-8 text-slate-600 hover:text-slate-900"
          >
            <Settings className="h-4 w-4" />
          </Button>
        </Tooltip>

        {/* Export Dropdown */}
        <div className="relative">
          <Button
            variant="primary"
            size="sm"
            onClick={() => setShowExportMenu(!showExportMenu)}
            rightIcon={<ChevronDown className="h-3.5 w-3.5" />}
            leftIcon={<Download className="h-3.5 w-3.5" />}
          >
            Export
          </Button>

          {showExportMenu && (
            <>
              <div 
                className="fixed inset-0 z-30" 
                onClick={() => setShowExportMenu(false)} 
              />
              <div className="absolute right-0 mt-1.5 w-52 rounded-lg border border-slate-200 bg-white py-1 shadow-dropdown z-40 animate-in fade-in zoom-in-95 duration-100">
                <button
                  onClick={handleExportLatex}
                  className="w-full px-3 py-2 text-left text-xs font-medium text-slate-700 hover:bg-slate-50 flex items-center justify-between"
                >
                  <span className="flex items-center gap-2">
                    <Code className="h-4 w-4 text-indigo-600" />
                    LaTeX Source (.tex)
                  </span>
                  <Badge variant="success" className="text-[10px]">Ready</Badge>
                </button>

                <button
                  onClick={handleExportPdf}
                  className="w-full px-3 py-2 text-left text-xs font-medium text-slate-700 hover:bg-slate-50 flex items-center justify-between"
                >
                  <span className="flex items-center gap-2">
                    <FileText className="h-4 w-4 text-rose-600" />
                    Compiled PDF (.pdf)
                  </span>
                  <Badge variant="success" className="text-[10px]">Ready</Badge>
                </button>

                <button
                  onClick={handleExportDocx}
                  className="w-full px-3 py-2 text-left text-xs font-medium text-slate-700 hover:bg-slate-50 flex items-center justify-between opacity-80"
                >
                  <span className="flex items-center gap-2">
                    <FileText className="h-4 w-4 text-blue-600" />
                    Word Document (.docx)
                  </span>
                  <Badge variant="outline" className="text-[10px]">Future</Badge>
                </button>
              </div>
            </>
          )}
        </div>

        {/* User Profile Placeholder */}
        <div className="h-8 w-8 rounded-full bg-gradient-to-tr from-indigo-600 to-violet-500 text-white flex items-center justify-center font-semibold text-xs border border-white shadow-xs ml-1 cursor-pointer">
          U
        </div>
      </div>
    </header>
  );
};
