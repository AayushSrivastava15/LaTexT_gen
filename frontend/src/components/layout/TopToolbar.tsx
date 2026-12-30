import React, { useState, useEffect } from 'react';
import {
  FileText,
  Code,
  Eye,
  Download,
  Settings,
  Check,
  Loader2,
  ChevronDown,
  ChevronLeft,
  Save,
  LogOut,
  Pencil,
} from 'lucide-react';
import { useEditorStore } from '@/app/store/editorStore';
import { useAuth } from '@/app/providers/AuthProvider';
import { Button } from '@/components/ui/Button';
import { Tooltip } from '@/components/ui/Tooltip';
import { Badge } from '@/components/ui/Badge';
import { useToast } from '@/components/ui/Toast';
import { Link, useNavigate } from 'react-router-dom';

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
  } = useEditorStore();

  const { user, signOut } = useAuth();
  const navigate = useNavigate();
  const { success, info, error } = useToast();
  const [isEditingTitle, setIsEditingTitle] = useState(false);
  const [titleInput, setTitleInput] = useState(document.title);
  const [showExportMenu, setShowExportMenu] = useState(false);
  const [showAccountMenu, setShowAccountMenu] = useState(false);

  // Global Ctrl+S / Cmd+S shortcut
  useEffect(() => {
    const handleKeyDown = (e: KeyboardEvent) => {
      if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 's') {
        e.preventDefault();
        saveDocument()
          .then(() => success('Document Saved', 'Your changes are persisted.'))
          .catch(() => error('Save Failed', 'Unable to save document right now.'));
      }
    };
    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, [saveDocument, success, error]);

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
    } catch {
      error('PDF Download Failed', 'Please compile your document successfully before downloading.');
    }
  };

  const handleExportDocx = () => {
    setShowExportMenu(false);
    info('DOCX Export', 'Word DOCX export is scheduled for a future phase.');
  };

  const handleSignOut = async () => {
    setShowAccountMenu(false);
    await signOut();
    navigate('/login');
  };

  const userInitial = (user?.displayName?.[0] || user?.email?.[0] || 'U').toUpperCase();
  const isCompiling = ['QUEUED', 'PREPARING', 'COMPILING', 'PROCESSING_OUTPUT', 'UPLOADING'].includes(
    compilationStatus
  );

  return (
    <header className="h-14 border-b border-slate-200/90 bg-white px-3 sm:px-4 flex items-center justify-between gap-2 select-none shrink-0 z-20 shadow-[0_1px_2px_rgba(15,23,42,0.03)]">
      {/* Left: Back, Editable Title & Status Pills */}
      <div className="flex items-center gap-2 sm:gap-2.5 min-w-0">
        <Tooltip
          content="Back to Dashboard"
          description="Return to your documents and templates"
        >
          <Link to="/dashboard" className="inline-flex">
            <Button
              variant="ghost"
              size="icon"
              className="h-8 w-8 text-slate-500 hover:text-slate-900 hover:bg-slate-100"
              aria-label="Back to Dashboard"
            >
              <ChevronLeft className="h-5 w-5" />
            </Button>
          </Link>
        </Tooltip>

        <div className="h-5 w-px bg-slate-200 shrink-0" />

        <div className="flex items-center gap-2 min-w-0">
          {isEditingTitle ? (
            <input
              type="text"
              value={titleInput}
              placeholder="Enter document title..."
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
              className="h-8 px-2.5 font-semibold text-sm text-slate-900 placeholder:text-slate-400 border border-indigo-500 rounded-md bg-white focus:outline-none focus:ring-2 focus:ring-indigo-500/20 w-52 sm:w-64"
            />
          ) : (
            <Tooltip
              content="Rename Document"
              description="Click to edit the document title"
            >
              <button
                type="button"
                onClick={() => {
                  setTitleInput(document.title);
                  setIsEditingTitle(true);
                }}
                className="group/title flex items-center gap-1.5 text-sm font-semibold text-slate-900 truncate max-w-[160px] sm:max-w-[240px] md:max-w-[280px] px-2 py-1 -mx-1 rounded-md hover:bg-slate-100 cursor-text transition-colors text-left"
              >
                <span className="truncate">{document.title || 'Untitled Document'}</span>
                <Pencil className="h-3 w-3 text-slate-400 opacity-0 group-hover/title:opacity-100 transition-opacity shrink-0" />
              </button>
            </Tooltip>
          )}

          {/* Save Status Pill */}
          <div className="hidden md:flex items-center gap-1.5 shrink-0">
            {saveStatus === 'Saving...' ? (
              <Tooltip content="Saving..." description="Syncing your document changes">
                <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-full bg-amber-50 border border-amber-200/80 text-[11px] font-medium text-amber-700 whitespace-nowrap">
                  <Loader2 className="h-3 w-3 animate-spin" />
                  Saving...
                </span>
              </Tooltip>
            ) : saveStatus === 'Saved' ? (
              <Tooltip
                content="All Changes Saved"
                description="Document is synced and up to date"
                shortcut="Ctrl+S"
              >
                <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-full bg-slate-50 border border-slate-200 text-[11px] font-medium text-slate-600 whitespace-nowrap">
                  <Check className="h-3 w-3 text-emerald-600" />
                  Saved
                </span>
              </Tooltip>
            ) : (
              <Tooltip
                content="Save Document"
                description="Persist your unsaved edits to the backend"
                shortcut="Ctrl+S"
              >
                <button
                  type="button"
                  onClick={() => saveDocument()}
                  className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full bg-indigo-50 hover:bg-indigo-100 border border-indigo-200 text-[11px] font-semibold text-indigo-700 transition-colors whitespace-nowrap"
                >
                  <Save className="h-3 w-3" />
                  Save
                </button>
              </Tooltip>
            )}

            {/* Compilation Pipeline Status Pill */}
            {isCompiling ? (
              <Tooltip
                content="Compiling PDF"
                description="Rendering your latest LaTeX changes"
              >
                <span className="inline-flex items-center gap-1.5 px-2 py-0.5 rounded-full bg-indigo-50 border border-indigo-200/80 text-[11px] font-mono font-medium text-indigo-700 whitespace-nowrap">
                  <span className="h-1.5 w-1.5 rounded-full bg-indigo-500 animate-pulse" />
                  Compiling
                </span>
              </Tooltip>
            ) : compilationStatus === 'FAILED' ? (
              <Tooltip
                content="Compilation Failed"
                description="Open the preview pane to inspect error details"
              >
                <span className="inline-flex items-center gap-1.5 px-2 py-0.5 rounded-full bg-rose-50 border border-rose-200 text-[11px] font-mono font-medium text-rose-700 whitespace-nowrap">
                  <span className="h-1.5 w-1.5 rounded-full bg-rose-500" />
                  Error
                </span>
              </Tooltip>
            ) : compilationStatus === 'COMPLETED' ? (
              <Tooltip
                content="PDF Preview Ready"
                description={`Latest compiled PDF matches version ${compiledDocumentVersion ?? 1}`}
              >
                <span className="inline-flex items-center gap-1.5 px-2 py-0.5 rounded-full bg-emerald-50 border border-emerald-200/80 text-[11px] font-mono font-medium text-emerald-700 whitespace-nowrap">
                  <span className="h-1.5 w-1.5 rounded-full bg-emerald-500" />
                  PDF Ready {compiledDocumentVersion ? `v${compiledDocumentVersion}` : ''}
                </span>
              </Tooltip>
            ) : null}
          </div>
        </div>
      </div>

      {/* Center: Panel View Toggles */}
      <div className="hidden lg:flex items-center gap-1 bg-slate-100 p-1 rounded-lg border border-slate-200/80 shrink-0">
        <Tooltip
          content="Document Editor"
          description="Show or hide the visual WYSIWYG editor panel"
        >
          <button
            type="button"
            onClick={() => togglePanel('showRichEditor')}
            className={`flex items-center gap-1.5 px-2.5 py-1 text-xs font-medium rounded-md transition-all whitespace-nowrap ${
              panels.showRichEditor
                ? 'bg-white text-slate-900 shadow-xs border border-slate-200/70'
                : 'text-slate-500 hover:text-slate-900 hover:bg-slate-200/50'
            }`}
          >
            <FileText className="h-3.5 w-3.5" />
            <span>Document</span>
          </button>
        </Tooltip>

        <Tooltip
          content="LaTeX Source"
          description="Show or hide the live generated LaTeX code panel"
        >
          <button
            type="button"
            onClick={() => togglePanel('showLatexEditor')}
            className={`flex items-center gap-1.5 px-2.5 py-1 text-xs font-medium rounded-md transition-all whitespace-nowrap ${
              panels.showLatexEditor
                ? 'bg-white text-slate-900 shadow-xs border border-slate-200/70'
                : 'text-slate-500 hover:text-slate-900 hover:bg-slate-200/50'
            }`}
          >
            <Code className="h-3.5 w-3.5" />
            <span>LaTeX</span>
          </button>
        </Tooltip>

        <Tooltip
          content="PDF Preview"
          description="Show or hide the compiled PDF & direct edit preview"
        >
          <button
            type="button"
            onClick={() => togglePanel('showPdfPreview')}
            className={`flex items-center gap-1.5 px-2.5 py-1 text-xs font-medium rounded-md transition-all whitespace-nowrap ${
              panels.showPdfPreview
                ? 'bg-white text-slate-900 shadow-xs border border-slate-200/70'
                : 'text-slate-500 hover:text-slate-900 hover:bg-slate-200/50'
            }`}
          >
            <Eye className="h-3.5 w-3.5" />
            <span>Preview</span>
          </button>
        </Tooltip>
      </div>

      {/* Right: Settings, Export Dropdown, User Account */}
      <div className="flex items-center gap-1.5 sm:gap-2 shrink-0">
        <Tooltip
          content="Document Settings"
          description="Configure class, font size, paper size, and author"
        >
          <Button
            variant="ghost"
            size="icon"
            onClick={onOpenSettings}
            className="h-8 w-8 text-slate-600 hover:text-slate-900 hover:bg-slate-100"
            aria-label="Document Settings"
          >
            <Settings className="h-4 w-4" />
          </Button>
        </Tooltip>

        {/* Export Dropdown */}
        <div className="relative">
          <Tooltip
            content="Export Document"
            description="Download as .tex source or compiled .pdf"
          >
            <Button
              variant="primary"
              size="sm"
              onClick={() => setShowExportMenu((prev) => !prev)}
              rightIcon={<ChevronDown className="h-3.5 w-3.5" />}
              leftIcon={<Download className="h-3.5 w-3.5" />}
              className="whitespace-nowrap"
            >
              Export
            </Button>
          </Tooltip>

          {showExportMenu && (
            <>
              <div
                className="fixed inset-0 z-30"
                onClick={() => setShowExportMenu(false)}
              />
              <div className="absolute right-0 mt-1.5 w-56 rounded-xl border border-slate-200 bg-white py-1.5 shadow-dropdown z-40 animate-in fade-in zoom-in-95 duration-100">
                <button
                  onClick={handleExportLatex}
                  className="w-full px-3.5 py-2 text-left text-xs font-medium text-slate-700 hover:bg-slate-50 flex items-center justify-between"
                >
                  <span className="flex items-center gap-2">
                    <Code className="h-4 w-4 text-indigo-600" />
                    LaTeX Source (.tex)
                  </span>
                  <Badge variant="success" className="text-[10px]">Ready</Badge>
                </button>

                <button
                  onClick={handleExportPdf}
                  className="w-full px-3.5 py-2 text-left text-xs font-medium text-slate-700 hover:bg-slate-50 flex items-center justify-between"
                >
                  <span className="flex items-center gap-2">
                    <FileText className="h-4 w-4 text-rose-600" />
                    Compiled PDF (.pdf)
                  </span>
                  <Badge variant="success" className="text-[10px]">Ready</Badge>
                </button>

                <button
                  onClick={handleExportDocx}
                  className="w-full px-3.5 py-2 text-left text-xs font-medium text-slate-700 hover:bg-slate-50 flex items-center justify-between opacity-75"
                >
                  <span className="flex items-center gap-2">
                    <FileText className="h-4 w-4 text-blue-600" />
                    Word Document (.docx)
                  </span>
                  <Badge variant="outline" className="text-[10px]">Soon</Badge>
                </button>
              </div>
            </>
          )}
        </div>

        {/* Account Menu */}
        <div className="relative">
          <Tooltip
            content={user?.displayName || 'Account'}
            description={user?.email || 'Manage your signed-in session'}
          >
            <button
              type="button"
              onClick={() => setShowAccountMenu((prev) => !prev)}
              className="h-8 w-8 rounded-full bg-gradient-to-tr from-indigo-600 to-violet-500 text-white flex items-center justify-center font-semibold text-xs border border-white shadow-xs hover:ring-2 hover:ring-indigo-500/30 transition-all"
              aria-label="Account Menu"
            >
              {userInitial}
            </button>
          </Tooltip>

          {showAccountMenu && (
            <>
              <div
                className="fixed inset-0 z-30"
                onClick={() => setShowAccountMenu(false)}
              />
              <div className="absolute right-0 mt-1.5 w-60 rounded-xl border border-slate-200 bg-white py-2 shadow-dropdown z-40">
                <div className="px-3.5 py-2 border-b border-slate-100">
                  <p className="text-xs font-semibold text-slate-900 truncate">
                    {user?.displayName || 'Signed-in User'}
                  </p>
                  <p className="text-[11px] text-slate-500 truncate">
                    {user?.email || 'Authenticated session'}
                  </p>
                </div>
                <button
                  onClick={handleSignOut}
                  className="w-full px-3.5 py-2 text-left text-xs font-medium text-rose-600 hover:bg-rose-50 flex items-center gap-2 transition-colors"
                >
                  <LogOut className="h-3.5 w-3.5" />
                  Sign Out
                </button>
              </div>
            </>
          )}
        </div>
      </div>
    </header>
  );
};
