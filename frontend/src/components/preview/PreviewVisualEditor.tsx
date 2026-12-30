import React, { useEffect, useMemo, useRef, useState, useCallback } from 'react';
import { useEditor, EditorContent } from '@tiptap/react';
import { getTiptapExtensions } from '@/lib/editor/tiptap-config';
import { TiptapDocumentMapper } from '@/lib/editor/tiptap-document-mapper';
import { useEditorStore } from '@/app/store/editorStore';
import { Tooltip } from '@/components/ui/Tooltip';
import {
  Bold,
  Italic,
  Underline as UnderlineIcon,
  List,
  ListOrdered,
  Quote,
  Minus,
  Undo,
  Redo,
  ChevronDown,
  Check,
  AlignLeft,
  AlignCenter,
  AlignRight,
  Link as LinkIcon,
} from 'lucide-react';

export interface PreviewVisualEditorProps {
  zoomLevel: number;
  onRegisterFlush?: (flushFn: (() => void) | null) => void;
}

export const PreviewVisualEditor: React.FC<PreviewVisualEditorProps> = ({
  zoomLevel,
  onRegisterFlush,
}) => {
  const { document, documentVersion, onTiptapUpdate } = useEditorStore();
  const isSettingExternalContent = useRef(false);
  const debounceTimer = useRef<ReturnType<typeof setTimeout> | null>(null);
  const hasPendingEdit = useRef(false);
  const [showHeadingMenu, setShowHeadingMenu] = useState(false);

  const extensions = useMemo(() => getTiptapExtensions(), []);

  const editor = useEditor({
    extensions,
    content: TiptapDocumentMapper.toTiptapJson(document),
    onUpdate: ({ editor: instance }) => {
      if (isSettingExternalContent.current) return;
      hasPendingEdit.current = true;
      if (debounceTimer.current) clearTimeout(debounceTimer.current);

      debounceTimer.current = setTimeout(() => {
        hasPendingEdit.current = false;
        debounceTimer.current = null;
        onTiptapUpdate(instance.getJSON());
      }, 80);
    },
    editorProps: {
      attributes: {
        class: 'focus:outline-none min-h-[760px]',
      },
    },
  });

  const flushPendingEdits = useCallback(() => {
    if (debounceTimer.current) {
      clearTimeout(debounceTimer.current);
      debounceTimer.current = null;
    }
    if (editor && hasPendingEdit.current) {
      hasPendingEdit.current = false;
      onTiptapUpdate(editor.getJSON());
    }
  }, [editor, onTiptapUpdate]);

  useEffect(() => {
    onRegisterFlush?.(flushPendingEdits);
    return () => {
      flushPendingEdits();
      onRegisterFlush?.(null);
    };
  }, [flushPendingEdits, onRegisterFlush]);

  useEffect(() => {
    if (!editor || editor.isFocused) return;
    const targetJson = TiptapDocumentMapper.toTiptapJson(document);
    const currentJson = editor.getJSON();
    if (JSON.stringify(currentJson.content) !== JSON.stringify(targetJson.content)) {
      isSettingExternalContent.current = true;
      editor.commands.setContent(targetJson, { emitUpdate: false });
      setTimeout(() => {
        isSettingExternalContent.current = false;
      }, 30);
    }
  }, [editor, document, documentVersion]);

  if (!editor) {
    return (
      <div className="flex-1 flex items-center justify-center bg-slate-200/90 text-slate-500 text-xs">
        Initializing interactive preview editor...
      </div>
    );
  }

  const handleLink = () => {
    const previousUrl = editor.getAttributes('link').href;
    const url = window.prompt('Enter hyperlink URL (leave empty to remove):', previousUrl);
    if (url === null) return;
    if (url.trim() === '') {
      editor.chain().focus().extendMarkRange('link').unsetLink().run();
      return;
    }
    editor.chain().focus().extendMarkRange('link').setLink({ href: url.trim() }).run();
  };

  const getCurrentBlockLabel = () => {
    if (editor.isActive('heading', { level: 1 })) return 'H1';
    if (editor.isActive('heading', { level: 2 })) return 'H2';
    if (editor.isActive('heading', { level: 3 })) return 'H3';
    return 'Text';
  };

  const btnCls = (active: boolean) =>
    `p-1 rounded hover:bg-slate-700 transition-colors shrink-0 ${
      active ? 'bg-indigo-600 text-white' : 'text-slate-300 hover:text-white'
    }`;

  const scale = Math.max(0.3, Math.min(3, zoomLevel / 100));
  const isResume = document.templateId === 'resume';

  return (
    <div className="flex-1 flex flex-col overflow-hidden bg-slate-200/90">
      {/* Compact Formatting Bar */}
      <div className="h-9 bg-slate-900 border-b border-slate-700/80 px-3 flex items-center justify-between gap-2 shrink-0 select-none overflow-x-auto whitespace-nowrap">
        <div className="flex items-center gap-0.5 shrink-0">
          <Tooltip content="Undo" description="Revert last edit" shortcut="Ctrl+Z">
            <button
              type="button"
              onClick={() => editor.chain().focus().undo().run()}
              disabled={!editor.can().undo()}
              className="p-1 rounded hover:bg-slate-700 disabled:opacity-35 text-slate-300 transition-colors shrink-0"
              aria-label="Undo"
            >
              <Undo className="h-3.5 w-3.5" />
            </button>
          </Tooltip>

          <Tooltip content="Redo" description="Reapply undone edit" shortcut="Ctrl+Y">
            <button
              type="button"
              onClick={() => editor.chain().focus().redo().run()}
              disabled={!editor.can().redo()}
              className="p-1 rounded hover:bg-slate-700 disabled:opacity-35 text-slate-300 transition-colors shrink-0"
              aria-label="Redo"
            >
              <Redo className="h-3.5 w-3.5" />
            </button>
          </Tooltip>

          <div className="h-3.5 w-px bg-slate-700 mx-1 shrink-0" />

          <div className="relative shrink-0">
            <Tooltip content="Block Style" description="Switch paragraph or heading level">
              <button
                type="button"
                onClick={() => setShowHeadingMenu((prev) => !prev)}
                className="flex items-center gap-1 px-2 py-0.5 text-[11px] font-medium rounded border border-slate-600 bg-slate-800 hover:bg-slate-700 text-slate-200 transition-colors whitespace-nowrap"
              >
                <span>{getCurrentBlockLabel()}</span>
                <ChevronDown className="h-3 w-3 text-slate-400" />
              </button>
            </Tooltip>

            {showHeadingMenu && (
              <>
                <div className="fixed inset-0 z-30" onClick={() => setShowHeadingMenu(false)} />
                <div className="absolute left-0 mt-1 w-36 bg-white border border-slate-200 rounded-lg shadow-dropdown py-1 z-40 text-xs">
                  {[
                    { label: 'Paragraph', active: editor.isActive('paragraph') && !editor.isActive('heading'), action: () => editor.chain().focus().setParagraph().run() },
                    { label: 'Heading 1', active: editor.isActive('heading', { level: 1 }), action: () => editor.chain().focus().toggleHeading({ level: 1 }).run() },
                    { label: 'Heading 2', active: editor.isActive('heading', { level: 2 }), action: () => editor.chain().focus().toggleHeading({ level: 2 }).run() },
                    { label: 'Heading 3', active: editor.isActive('heading', { level: 3 }), action: () => editor.chain().focus().toggleHeading({ level: 3 }).run() },
                  ].map((item) => (
                    <button
                      key={item.label}
                      type="button"
                      onClick={() => {
                        item.action();
                        setShowHeadingMenu(false);
                      }}
                      className="w-full px-3 py-1.5 text-left hover:bg-slate-50 flex items-center justify-between text-slate-800"
                    >
                      <span>{item.label}</span>
                      {item.active && <Check className="h-3 w-3 text-indigo-600" />}
                    </button>
                  ))}
                </div>
              </>
            )}
          </div>

          <div className="h-3.5 w-px bg-slate-700 mx-1 shrink-0" />

          <Tooltip content="Bold" description="Apply bold formatting" shortcut="Ctrl+B">
            <button type="button" onClick={() => editor.chain().focus().toggleBold().run()} className={btnCls(editor.isActive('bold'))} aria-label="Bold">
              <Bold className="h-3.5 w-3.5" />
            </button>
          </Tooltip>
          <Tooltip content="Italic" description="Apply italic formatting" shortcut="Ctrl+I">
            <button type="button" onClick={() => editor.chain().focus().toggleItalic().run()} className={btnCls(editor.isActive('italic'))} aria-label="Italic">
              <Italic className="h-3.5 w-3.5" />
            </button>
          </Tooltip>
          <Tooltip content="Underline" description="Underline selected text" shortcut="Ctrl+U">
            <button type="button" onClick={() => editor.chain().focus().toggleUnderline().run()} className={btnCls(editor.isActive('underline'))} aria-label="Underline">
              <UnderlineIcon className="h-3.5 w-3.5" />
            </button>
          </Tooltip>

          <div className="h-3.5 w-px bg-slate-700 mx-1 shrink-0" />

          <Tooltip content="Align Left" description="Align text left">
            <button type="button" onClick={() => editor.chain().focus().setTextAlign('left').run()} className={btnCls(editor.isActive({ textAlign: 'left' }))} aria-label="Align Left">
              <AlignLeft className="h-3.5 w-3.5" />
            </button>
          </Tooltip>
          <Tooltip content="Align Center" description="Center current block">
            <button type="button" onClick={() => editor.chain().focus().setTextAlign('center').run()} className={btnCls(editor.isActive({ textAlign: 'center' }))} aria-label="Align Center">
              <AlignCenter className="h-3.5 w-3.5" />
            </button>
          </Tooltip>
          <Tooltip content="Align Right" description="Align text right">
            <button type="button" onClick={() => editor.chain().focus().setTextAlign('right').run()} className={btnCls(editor.isActive({ textAlign: 'right' }))} aria-label="Align Right">
              <AlignRight className="h-3.5 w-3.5" />
            </button>
          </Tooltip>

          <div className="h-3.5 w-px bg-slate-700 mx-1 shrink-0" />

          <Tooltip content="Bullet List" description="Toggle unordered list">
            <button type="button" onClick={() => editor.chain().focus().toggleBulletList().run()} className={btnCls(editor.isActive('bulletList'))} aria-label="Bullet List">
              <List className="h-3.5 w-3.5" />
            </button>
          </Tooltip>
          <Tooltip content="Numbered List" description="Toggle numbered list">
            <button type="button" onClick={() => editor.chain().focus().toggleOrderedList().run()} className={btnCls(editor.isActive('orderedList'))} aria-label="Ordered List">
              <ListOrdered className="h-3.5 w-3.5" />
            </button>
          </Tooltip>
          <Tooltip content="Blockquote" description="Format as quote block">
            <button type="button" onClick={() => editor.chain().focus().toggleBlockquote().run()} className={btnCls(editor.isActive('blockquote'))} aria-label="Blockquote">
              <Quote className="h-3.5 w-3.5" />
            </button>
          </Tooltip>
          <Tooltip content="Divider" description="Insert horizontal rule">
            <button type="button" onClick={() => editor.chain().focus().setHorizontalRule().run()} className={btnCls(false)} aria-label="Horizontal Divider">
              <Minus className="h-3.5 w-3.5" />
            </button>
          </Tooltip>
          <Tooltip content="Link" description="Insert or remove hyperlink">
            <button type="button" onClick={handleLink} className={btnCls(editor.isActive('link'))} aria-label="Insert Link">
              <LinkIcon className="h-3.5 w-3.5" />
            </button>
          </Tooltip>
        </div>

        <span className="hidden xl:inline-flex items-center gap-1.5 text-[10px] font-medium text-emerald-400 shrink-0">
          <span className="h-1.5 w-1.5 rounded-full bg-emerald-400 animate-pulse" />
          Live LaTeX sync
        </span>
      </div>

      {/* Scrollable A4 Typeset Canvas */}
      <div className="flex-1 overflow-auto px-3 py-5 flex justify-center items-start select-text">
        <div
          style={{
            transform: scale === 1 ? undefined : `scale(${scale})`,
            transformOrigin: 'top center',
          }}
          className={`preview-paper-canvas ${isResume ? 'preview-paper-resume' : ''}`}
        >
          <EditorContent editor={editor} />
        </div>
      </div>
    </div>
  );
};
