import React, { useEffect, useRef, useState, useMemo } from 'react';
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
  Link as LinkIcon,
  Undo,
  Redo,
  ChevronDown,
  Check,
  AlignLeft,
  AlignCenter,
  AlignRight,
} from 'lucide-react';

export const RichTextEditor: React.FC = () => {
  const { document, documentVersion, onTiptapUpdate } = useEditorStore();
  const isSettingExternalContent = useRef(false);
  const debounceTimer = useRef<ReturnType<typeof setTimeout> | null>(null);
  const [showHeadingMenu, setShowHeadingMenu] = useState(false);

  const extensions = useMemo(() => getTiptapExtensions(), []);

  const editor = useEditor({
    extensions,
    content: TiptapDocumentMapper.toTiptapJson(document),
    onUpdate: ({ editor: instance }) => {
      if (isSettingExternalContent.current) return;

      if (debounceTimer.current) clearTimeout(debounceTimer.current);
      debounceTimer.current = setTimeout(() => {
        onTiptapUpdate(instance.getJSON());
      }, 80);
    },
    editorProps: {
      attributes: {
        class: 'focus:outline-none min-h-[750px] leading-relaxed',
      },
    },
  });

  useEffect(() => {
    if (!editor || editor.isFocused) return;

    const targetJson = TiptapDocumentMapper.toTiptapJson(document);
    const currentJson = editor.getJSON();

    if (JSON.stringify(currentJson.content) !== JSON.stringify(targetJson.content)) {
      isSettingExternalContent.current = true;
      editor.commands.setContent(targetJson, { emitUpdate: false });
      setTimeout(() => {
        isSettingExternalContent.current = false;
      }, 50);
    }
  }, [editor, document, documentVersion]);

  if (!editor) {
    return (
      <div className="h-full flex items-center justify-center bg-slate-50 text-slate-400 text-sm">
        Initializing Rich Text Editor...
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
    if (editor.isActive('heading', { level: 1 })) return 'Heading 1';
    if (editor.isActive('heading', { level: 2 })) return 'Heading 2';
    if (editor.isActive('heading', { level: 3 })) return 'Heading 3';
    return 'Paragraph';
  };

  const toolbarBtn = (active: boolean) =>
    `p-1.5 rounded-md hover:bg-slate-100 transition-colors shrink-0 ${
      active ? 'bg-indigo-50 text-indigo-600' : 'text-slate-600 hover:text-slate-900'
    }`;

  return (
    <div className="flex flex-col h-full bg-slate-100/70 border-r border-slate-200 overflow-hidden">
      {/* Complete Formatting Toolbar */}
      <div className="h-10 bg-white border-b border-slate-200 px-2.5 flex items-center gap-0.5 shrink-0 select-none overflow-x-auto whitespace-nowrap">
        <Tooltip content="Undo" description="Revert the last edit" shortcut="Ctrl+Z">
          <button
            type="button"
            onClick={() => editor.chain().focus().undo().run()}
            disabled={!editor.can().undo()}
            className="p-1.5 rounded-md hover:bg-slate-100 disabled:opacity-35 transition-colors text-slate-600 shrink-0"
            aria-label="Undo"
          >
            <Undo className="h-4 w-4" />
          </button>
        </Tooltip>

        <Tooltip content="Redo" description="Reapply the last undone edit" shortcut="Ctrl+Y">
          <button
            type="button"
            onClick={() => editor.chain().focus().redo().run()}
            disabled={!editor.can().redo()}
            className="p-1.5 rounded-md hover:bg-slate-100 disabled:opacity-35 transition-colors text-slate-600 shrink-0"
            aria-label="Redo"
          >
            <Redo className="h-4 w-4" />
          </button>
        </Tooltip>

        <div className="h-4 w-px bg-slate-200 mx-1 shrink-0" />

        {/* Paragraph / Heading Selector */}
        <div className="relative shrink-0">
          <Tooltip
            content="Text Style"
            description="Switch between paragraph text and LaTeX section headings"
          >
            <button
              type="button"
              onClick={() => setShowHeadingMenu((prev) => !prev)}
              className="flex items-center gap-1.5 px-2.5 py-1 text-xs font-medium rounded-md border border-slate-200 hover:bg-slate-50 transition-colors text-slate-800 whitespace-nowrap"
            >
              <span>{getCurrentBlockLabel()}</span>
              <ChevronDown className="h-3 w-3 text-slate-400" />
            </button>
          </Tooltip>

          {showHeadingMenu && (
            <>
              <div className="fixed inset-0 z-30" onClick={() => setShowHeadingMenu(false)} />
              <div className="absolute left-0 mt-1 w-40 bg-white border border-slate-200 rounded-lg shadow-dropdown py-1 z-40 text-xs">
                {[
                  { label: 'Paragraph', sub: 'Body text', active: editor.isActive('paragraph') && !editor.isActive('heading'), cls: '', action: () => editor.chain().focus().setParagraph().run() },
                  { label: 'Heading 1', sub: '\\section', active: editor.isActive('heading', { level: 1 }), cls: 'font-bold', action: () => editor.chain().focus().toggleHeading({ level: 1 }).run() },
                  { label: 'Heading 2', sub: '\\subsection', active: editor.isActive('heading', { level: 2 }), cls: 'font-semibold', action: () => editor.chain().focus().toggleHeading({ level: 2 }).run() },
                  { label: 'Heading 3', sub: '\\subsubsection', active: editor.isActive('heading', { level: 3 }), cls: 'font-medium', action: () => editor.chain().focus().toggleHeading({ level: 3 }).run() },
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
                    <span className="flex flex-col">
                      <span className={item.cls}>{item.label}</span>
                      <span className="text-[10px] font-mono text-slate-400">{item.sub}</span>
                    </span>
                    {item.active && <Check className="h-3.5 w-3.5 text-indigo-600" />}
                  </button>
                ))}
              </div>
            </>
          )}
        </div>

        <div className="h-4 w-px bg-slate-200 mx-1 shrink-0" />

        <Tooltip content="Bold" description="Wrap selection in \\textbf{...}" shortcut="Ctrl+B">
          <button
            type="button"
            onClick={() => editor.chain().focus().toggleBold().run()}
            className={toolbarBtn(editor.isActive('bold'))}
            aria-label="Bold"
          >
            <Bold className="h-4 w-4" />
          </button>
        </Tooltip>

        <Tooltip content="Italic" description="Wrap selection in \\textit{...}" shortcut="Ctrl+I">
          <button
            type="button"
            onClick={() => editor.chain().focus().toggleItalic().run()}
            className={toolbarBtn(editor.isActive('italic'))}
            aria-label="Italic"
          >
            <Italic className="h-4 w-4" />
          </button>
        </Tooltip>

        <Tooltip content="Underline" description="Wrap selection in \\underline{...}" shortcut="Ctrl+U">
          <button
            type="button"
            onClick={() => editor.chain().focus().toggleUnderline().run()}
            className={toolbarBtn(editor.isActive('underline'))}
            aria-label="Underline"
          >
            <UnderlineIcon className="h-4 w-4" />
          </button>
        </Tooltip>

        <div className="h-4 w-px bg-slate-200 mx-1 shrink-0" />

        <Tooltip content="Align Left" description="Align current block to the left margin">
          <button
            type="button"
            onClick={() => editor.chain().focus().setTextAlign('left').run()}
            className={toolbarBtn(editor.isActive({ textAlign: 'left' }))}
            aria-label="Align Left"
          >
            <AlignLeft className="h-4 w-4" />
          </button>
        </Tooltip>

        <Tooltip content="Align Center" description="Center current block (\\begin{center})">
          <button
            type="button"
            onClick={() => editor.chain().focus().setTextAlign('center').run()}
            className={toolbarBtn(editor.isActive({ textAlign: 'center' }))}
            aria-label="Align Center"
          >
            <AlignCenter className="h-4 w-4" />
          </button>
        </Tooltip>

        <Tooltip content="Align Right" description="Align current block to the right margin">
          <button
            type="button"
            onClick={() => editor.chain().focus().setTextAlign('right').run()}
            className={toolbarBtn(editor.isActive({ textAlign: 'right' }))}
            aria-label="Align Right"
          >
            <AlignRight className="h-4 w-4" />
          </button>
        </Tooltip>

        <div className="h-4 w-px bg-slate-200 mx-1 shrink-0" />

        <Tooltip content="Bullet List" description="Insert an unordered itemize list">
          <button
            type="button"
            onClick={() => editor.chain().focus().toggleBulletList().run()}
            className={toolbarBtn(editor.isActive('bulletList'))}
            aria-label="Bullet List"
          >
            <List className="h-4 w-4" />
          </button>
        </Tooltip>

        <Tooltip content="Numbered List" description="Insert an ordered enumerate list">
          <button
            type="button"
            onClick={() => editor.chain().focus().toggleOrderedList().run()}
            className={toolbarBtn(editor.isActive('orderedList'))}
            aria-label="Ordered List"
          >
            <ListOrdered className="h-4 w-4" />
          </button>
        </Tooltip>

        <Tooltip content="Blockquote" description="Format text as a quoted block">
          <button
            type="button"
            onClick={() => editor.chain().focus().toggleBlockquote().run()}
            className={toolbarBtn(editor.isActive('blockquote'))}
            aria-label="Blockquote"
          >
            <Quote className="h-4 w-4" />
          </button>
        </Tooltip>

        <Tooltip content="Horizontal Rule" description="Insert a dividing line across the page">
          <button
            type="button"
            onClick={() => editor.chain().focus().setHorizontalRule().run()}
            className={toolbarBtn(false)}
            aria-label="Horizontal Rule"
          >
            <Minus className="h-4 w-4" />
          </button>
        </Tooltip>

        <Tooltip content="Insert Link" description="Add or edit a clickable hyperlink (\\href)">
          <button
            type="button"
            onClick={handleLink}
            className={toolbarBtn(editor.isActive('link'))}
            aria-label="Insert Link"
          >
            <LinkIcon className="h-4 w-4" />
          </button>
        </Tooltip>
      </div>

      {/* Editor Content Scroll Container with Paper Sheet */}
      <div className="flex-1 overflow-y-auto px-4 py-5 flex justify-center">
        <div className="paper-canvas">
          <EditorContent editor={editor} />
        </div>
      </div>
    </div>
  );
};
