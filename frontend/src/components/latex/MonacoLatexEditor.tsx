import React, { useRef, useState, useEffect } from 'react';
import Editor, { OnMount } from '@monaco-editor/react';
import { 
  Copy, 
  Check, 
  Download, 
  AlertTriangle, 
  FileCode,
  Loader2,
  AlertCircle
} from 'lucide-react';
import { useEditorStore } from '@/app/store/editorStore';
import { Tooltip } from '@/components/ui/Tooltip';
import { useToast } from '@/components/ui/Toast';

export const MonacoLatexEditor: React.FC = () => {
  const { 
    latexSource, 
    warnings, 
    isGenerating, 
    compilationErrors,
    highlightedLatexLine,
    copyLatexToClipboard, 
    downloadTexFile 
  } = useEditorStore();

  const { success } = useToast();
  const [copied, setCopied] = useState(false);
  const [showWarningDetails, setShowWarningDetails] = useState(false);
  const editorRef = useRef<any>(null);
  const monacoRef = useRef<any>(null);

  const handleEditorDidMount: OnMount = (editor, monaco) => {
    editorRef.current = editor;
    monacoRef.current = monaco;

    monaco.editor.defineTheme('latex-dark-refined', {
      base: 'vs-dark',
      inherit: true,
      rules: [
        { token: 'keyword', foreground: '569cd6', fontStyle: 'bold' },
        { token: 'string', foreground: 'ce9178' },
        { token: 'comment', foreground: '6a9955', fontStyle: 'italic' },
        { token: 'delimiter', foreground: 'd4d4d4' },
      ],
      colors: {
        'editor.background': '#18181b', // Zinc-900 precision dark
        'editor.lineHighlightBackground': '#27272a',
        'editorGutter.background': '#18181b',
        'editorLineNumber.foreground': '#52525b',
        'editorLineNumber.activeForeground': '#a1a1aa',
      },
    });

    monaco.editor.setTheme('latex-dark-refined');
  };

  // Jump to error line when triggered from preview or error list
  useEffect(() => {
    if (editorRef.current && highlightedLatexLine) {
      editorRef.current.revealLineInCenter(highlightedLatexLine);
      editorRef.current.setPosition({ lineNumber: highlightedLatexLine, column: 1 });
      editorRef.current.focus();
    }
  }, [highlightedLatexLine]);

  // Set editor error markers when compilation errors occur
  useEffect(() => {
    if (editorRef.current && monacoRef.current) {
      const model = editorRef.current.getModel();
      if (!model) return;

      if (compilationErrors && compilationErrors.length > 0) {
        const markers = compilationErrors.map((err) => ({
          severity: monacoRef.current.MarkerSeverity.Error,
          startLineNumber: err.line || 1,
          startColumn: 1,
          endLineNumber: err.line || 1,
          endColumn: 100,
          message: err.message,
        }));
        monacoRef.current.editor.setModelMarkers(model, 'xelatex', markers);
      } else {
        monacoRef.current.editor.setModelMarkers(model, 'xelatex', []);
      }
    }
  }, [compilationErrors]);

  const handleCopy = async () => {
    const ok = await copyLatexToClipboard();
    if (ok) {
      setCopied(true);
      success('Copied LaTeX', 'Generated LaTeX copied to clipboard');
      setTimeout(() => setCopied(false), 2000);
    }
  };

  const lineCount = latexSource ? latexSource.split('\n').length : 0;
  const hasWarnings = warnings && warnings.length > 0;
  const hasErrors = compilationErrors && compilationErrors.length > 0;

  return (
    <div className="flex flex-col h-full bg-zinc-900 border-r border-zinc-800 overflow-hidden select-none">
      {/* Header Toolbar */}
      <div className="h-10 bg-zinc-900 border-b border-zinc-800 px-3 flex items-center justify-between shrink-0">
        {/* Left: Title, Live indicator, and Error/Warning pills */}
        <div className="flex items-center gap-2.5">
          <div className="flex items-center gap-1.5">
            <FileCode className="h-4 w-4 text-indigo-400" />
            <span className="text-xs font-semibold text-zinc-200 tracking-wide font-sans">
              Generated LaTeX
            </span>
          </div>

          {/* Live Indicator */}
          <Tooltip content="LaTeX is generated automatically from your document.">
            <div className="inline-flex items-center gap-1.5 px-2 py-0.5 rounded-full bg-emerald-950/80 border border-emerald-800/80 text-[10px] font-mono text-emerald-400 cursor-help">
              <span className="h-1.5 w-1.5 rounded-full bg-emerald-400 animate-pulse" />
              <span>LIVE</span>
            </div>
          </Tooltip>

          {/* Compile Error Pill */}
          {hasErrors && (
            <div className="inline-flex items-center gap-1 px-2 py-0.5 rounded-full bg-rose-950/80 border border-rose-800/80 text-[10px] font-mono text-rose-400">
              <AlertCircle className="h-3 w-3 text-rose-400" />
              <span>{compilationErrors.length} error{compilationErrors.length > 1 ? 's' : ''}</span>
            </div>
          )}

          {/* Warnings Pill if unsupported elements */}
          {hasWarnings && (
            <div className="relative">
              <button
                onClick={() => setShowWarningDetails(!showWarningDetails)}
                className="inline-flex items-center gap-1 px-2 py-0.5 rounded-full bg-amber-950/80 border border-amber-800/80 text-[10px] font-mono text-amber-300 hover:bg-amber-900/60 transition-colors"
              >
                <AlertTriangle className="h-3 w-3 text-amber-400" />
                <span>{warnings.length} warning{warnings.length > 1 ? 's' : ''}</span>
              </button>

              {showWarningDetails && (
                <>
                  <div className="fixed inset-0 z-30" onClick={() => setShowWarningDetails(false)} />
                  <div className="absolute left-0 mt-1.5 w-72 bg-zinc-800 border border-zinc-700 rounded-lg p-2.5 shadow-xl z-40 text-xs text-zinc-300">
                    <p className="font-semibold text-amber-300 mb-1 flex items-center gap-1">
                      <AlertTriangle className="h-3.5 w-3.5" />
                      Conversion Warnings:
                    </p>
                    <ul className="list-disc pl-4 space-y-1 text-[11px] text-zinc-400 max-h-36 overflow-y-auto">
                      {warnings.map((w, idx) => (
                        <li key={idx}>{w}</li>
                      ))}
                    </ul>
                  </div>
                </>
              )}
            </div>
          )}

          {isGenerating && (
            <span className="flex items-center gap-1 text-[11px] text-zinc-400 font-mono">
              <Loader2 className="h-3 w-3 animate-spin text-indigo-400" />
              Generating...
            </span>
          )}
        </div>

        {/* Right: Copy & Download .tex Actions */}
        <div className="flex items-center gap-1.5">
          <Tooltip content="Copy LaTeX Source">
            <button
              onClick={handleCopy}
              disabled={!latexSource}
              className="flex items-center gap-1 px-2.5 py-1 rounded text-xs font-mono font-medium text-zinc-300 hover:text-white hover:bg-zinc-800 disabled:opacity-40 transition-colors"
            >
              {copied ? (
                <>
                  <Check className="h-3.5 w-3.5 text-emerald-400" />
                  <span className="text-emerald-400">Copied</span>
                </>
              ) : (
                <>
                  <Copy className="h-3.5 w-3.5 text-zinc-400" />
                  <span>Copy</span>
                </>
              )}
            </button>
          </Tooltip>

          <div className="h-3.5 w-px bg-zinc-800 mx-0.5" />

          {/* Download .tex Button */}
          <Tooltip content="Download .tex source file">
            <button
              onClick={downloadTexFile}
              disabled={!latexSource}
              className="flex items-center gap-1 px-2.5 py-1 rounded bg-indigo-600 hover:bg-indigo-500 text-white text-xs font-mono font-medium shadow-xs disabled:opacity-40 transition-colors"
            >
              <Download className="h-3 w-3" />
              <span>Download .tex</span>
            </button>
          </Tooltip>
        </div>
      </div>

      {/* Monaco Editor Container (Read-Only live view) */}
      <div className="flex-1 w-full relative">
        {latexSource ? (
          <Editor
            height="100%"
            defaultLanguage="latex"
            language="latex"
            value={latexSource}
            theme="vs-dark"
            onMount={handleEditorDidMount}
            options={{
              readOnly: true, // Read-only generated output
              fontSize: 13,
              fontFamily: "'JetBrains Mono', 'Fira Code', 'Cascadia Code', 'Consolas', monospace",
              fontLigatures: true,
              lineNumbers: 'on',
              minimap: { enabled: false },
              scrollBeyondLastLine: false,
              wordWrap: 'on',
              wrappingIndent: 'same',
              lineDecorationsWidth: 8,
              lineNumbersMinChars: 3,
              renderLineHighlight: 'all',
              cursorBlinking: 'solid',
              smoothScrolling: true,
              tabSize: 4,
              automaticLayout: true,
              padding: { top: 12, bottom: 12 },
              domReadOnly: true,
            }}
          />
        ) : (
          <div className="h-full flex flex-col items-center justify-center text-zinc-500 text-xs font-mono p-6 text-center space-y-2">
            <FileCode className="h-8 w-8 text-zinc-700" />
            <p className="font-semibold text-zinc-400">No content yet.</p>
            <p>Start writing in the visual editor to generate LaTeX automatically.</p>
          </div>
        )}
      </div>

      {/* Editor Status Bar */}
      <div className="h-6 bg-zinc-950 border-t border-zinc-800/80 px-3 flex items-center justify-between text-[11px] text-zinc-500 font-mono">
        <div className="flex items-center gap-2">
          <span>LaTeX (Read-Only Preview)</span>
          <span>•</span>
          <span>{lineCount} lines</span>
        </div>
        <div className="flex items-center gap-2">
          <span className="text-zinc-600">Generated from Canonical AST</span>
        </div>
      </div>
    </div>
  );
};
