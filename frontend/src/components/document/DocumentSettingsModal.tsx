import React, { useState } from 'react';
import { useEditorStore } from '@/app/store/editorStore';
import { Button } from '@/components/ui/Button';
import { X, Sliders, Check } from 'lucide-react';
import { useToast } from '@/components/ui/Toast';
import { Tooltip } from '@/components/ui/Tooltip';

interface DocumentSettingsModalProps {
  isOpen: boolean;
  onClose: () => void;
}

export const DocumentSettingsModal: React.FC<DocumentSettingsModalProps> = ({ isOpen, onClose }) => {
  const { document, setDocument, regenerateLatex } = useEditorStore();
  const { success } = useToast();

  const [docClass, setDocClass] = useState(document.settings?.documentClass || 'article');
  const [fontSize, setFontSize] = useState(document.settings?.fontSize || '11pt');
  const [paperSize, setPaperSize] = useState(document.settings?.paperSize || 'a4paper');
  const [author, setAuthor] = useState(document.metadata?.author || '');

  if (!isOpen) return null;

  const handleSave = () => {
    const updated = {
      ...document,
      metadata: {
        ...document.metadata,
        author: author.trim(),
        updatedAt: new Date().toISOString(),
      },
      settings: {
        ...document.settings,
        documentClass: docClass as any,
        fontSize: fontSize as any,
        paperSize: paperSize as any,
      },
    };

    setDocument(updated);
    regenerateLatex();
    success('Settings Updated', 'Document settings saved and LaTeX re-rendered.');
    onClose();
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 backdrop-blur-xs p-4 animate-in fade-in duration-150">
      <div className="bg-white rounded-xl border border-slate-200 shadow-xl max-w-md w-full overflow-hidden animate-in zoom-in-95 duration-150">
        <div className="flex items-center justify-between px-5 py-4 border-b border-slate-200">
          <div className="flex items-center gap-2">
            <Sliders className="h-5 w-5 text-indigo-600" />
            <h3 className="font-semibold text-slate-900 text-sm">Document Settings</h3>
          </div>
          <Tooltip content="Close Settings" description="Discard unsaved settings changes">
            <button
              onClick={onClose}
              className="text-slate-400 hover:text-slate-600 rounded p-1 transition-colors"
              aria-label="Close Settings"
            >
              <X className="h-4 w-4" />
            </button>
          </Tooltip>
        </div>

        <div className="p-5 space-y-4 text-sm">
          {/* Document Class */}
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">
              Document Class (LaTeX)
            </label>
            <p className="text-[11px] text-slate-400 mb-1.5">Sets the generated \documentclass preamble structure.</p>
            <select
              value={docClass}
              onChange={(e) => setDocClass(e.target.value as any)}
              className="w-full h-9 rounded-md border border-slate-300 bg-white px-3 text-sm text-slate-800 focus:outline-none focus:ring-1 focus:ring-indigo-500"
            >
              <option value="article">Article (Standard, Papers)</option>
              <option value="report">Report (Long formal reports, Chapters)</option>
              <option value="book">Book (Monographs, Books)</option>
              <option value="resume">Resume / CV (Compact margins)</option>
            </select>
          </div>

          {/* Font Size */}
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1.5">
              Base Font Size
            </label>
            <div className="grid grid-cols-3 gap-2">
              {['10pt', '11pt', '12pt'].map((size) => (
                <button
                  key={size}
                  type="button"
                  onClick={() => setFontSize(size as any)}
                  className={`h-8 rounded border text-xs font-medium transition-all ${
                    fontSize === size
                      ? 'border-indigo-600 bg-indigo-50 text-indigo-700 font-semibold'
                      : 'border-slate-300 text-slate-700 hover:bg-slate-50'
                  }`}
                >
                  {size}
                </button>
              ))}
            </div>
          </div>

          {/* Paper Size */}
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1.5">
              Paper Size
            </label>
            <div className="grid grid-cols-2 gap-2">
              {[
                { id: 'a4paper', label: 'A4 (210 x 297 mm)' },
                { id: 'letterpaper', label: 'US Letter (8.5 x 11 in)' },
              ].map((p) => (
                <button
                  key={p.id}
                  type="button"
                  onClick={() => setPaperSize(p.id as any)}
                  className={`h-8 rounded border text-xs font-medium transition-all ${
                    paperSize === p.id
                      ? 'border-indigo-600 bg-indigo-50 text-indigo-700 font-semibold'
                      : 'border-slate-300 text-slate-700 hover:bg-slate-50'
                  }`}
                >
                  {p.label}
                </button>
              ))}
            </div>
          </div>

          {/* Author */}
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1.5">
              Author Name
            </label>
            <input
              type="text"
              value={author}
              onChange={(e) => setAuthor(e.target.value)}
              placeholder="e.g. Alex Mercer"
              className="w-full h-9 rounded-md border border-slate-300 bg-white px-3 text-sm text-slate-800 placeholder:text-slate-400 focus:outline-none focus:ring-1 focus:ring-indigo-500"
            />
          </div>
        </div>

        <div className="flex items-center justify-end gap-2 px-5 py-3.5 bg-slate-50 border-t border-slate-200">
          <Button variant="ghost" size="sm" onClick={onClose}>
            Cancel
          </Button>
          <Button variant="primary" size="sm" onClick={handleSave}>
            Apply Changes
          </Button>
        </div>
      </div>
    </div>
  );
};
