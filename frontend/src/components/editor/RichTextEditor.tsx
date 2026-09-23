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
  Check
} from 'lucide-react';

export const RichTextEditor: React.FC = () => {
  const { document, onTiptapUpdate } = useEditorStore();
  const isSettingExternalContent = useRef(false);
  const debounceTimer = useRef<any>(null);
  const [showHeadingMenu, setShowHeadingMenu] = useState(false);

  const extensions = useMemo(() => getTiptapExtensions(), []);

  const editor = useEditor({
    extensions,
    content: TiptapDocumentMapper.toTiptapJson(document),
    onUpdate: ({ editor }) => {
      if (isSettingExternalContent.current) return;

      if (debounceTimer.current) clearTimeout(debounceTimer.current);

      // Debounce slightly (80ms) for snappy, fluid typing
      debounceTimer.current = setTimeout(() => {
        const json = editor.getJSON();
        onTiptapUpdate(json);
      }, 80);
    },
    editorProps: {
      attributes: {
        class: 'focus:outline-none min-h-[750px] leading-relaxed',
      },
    },
  });

  // When external document changes (e.g. template loaded or document switched)
  useEffect(() => {
    if (!editor) return;

    const targetJson = TiptapDocumentMapper.toTiptapJson(document);
    const currentJson = editor.getJSON();

    if (JSON.stringify(currentJson.content) !== JSON.stringify(targetJson.content)) {
      isSettingExternalContent.current = true;
      editor.commands.setContent(targetJson, { emitUpdate: false });
      setTimeout(() => {
        isSettingExternalContent.current = false;
      }, 50);
    }
  }, [document.id]);

  if (!editor) {
    return (
      <div className="h-full flex items-center justify-center bg-slate-50 text-slate-400 text-sm">
        Initializing Rich Text Editor...
      </div>
    );
  }

  const handleLink = () => {
    const previousUrl = editor.getAttributes('link').href;
    const url = window.prompt('Enter hyperlink URL:', previousUrl);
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

  return (
    <div className="flex flex-col h-full bg-slate-100/70 border-r border-slate-200 overflow-hidden">
      {/* Complete Formatting Toolbar */}
      <div className="h-10 bg-white border-b border-slate-200 px-3 flex items-center justify-between shrink-0 select-none overflow-x-auto gap-2">
        <div className="flex items-center gap-1">
          {/* Undo / Redo */}
          <Tooltip content="Undo (Ctrl+Z)">
            <button
              onClick={() => editor.chain().focus().undo().run()}
              disabled={!editor.can().undo()}
              className="p-1.5 rounded hover:bg-slate-100 disabled:opacity-40 transition-colors text-slate-600"
            >
              <Undo className="h-4 w-4" />
            </button>
          </Tooltip>

          <Tooltip content="Redo (Ctrl+Y)">
            <button
              onClick={() => editor.chain().focus().redo().run()}
              disabled={!editor.can().redo()}
              className="p-1.5 rounded hover:bg-slate-100 disabled:opacity-40 transition-colors text-slate-600"
            >
              <Redo className="h-4 w-4" />
            </button>
          </Tooltip>

          <div className="h-4 w-px bg-slate-200 mx-1" />

          {/* Paragraph / Heading Selector Dropdown */}
          <div className="relative">
            <button
              onClick={() => setShowHeadingMenu(!showHeadingMenu)}
              className="flex items-center gap-1.5 px-2.5 py-1 text-xs font-medium rounded-md border border-slate-200 hover:bg-slate-50 transition-colors text-slate-800"
            >
              <span>{getCurrentBlockLabel()}</span>
              <ChevronDown className="h-3 w-3 text-slate-400" />
            </button>

            {showHeadingMenu && (
              <>
                <div className="fixed inset-0 z-30" onClick={() => setShowHeadingMenu(false)} />
                <div className="absolute left-0 mt-1 w-36 bg-white border border-slate-200 rounded-lg shadow-dropdown py-1 z-40 text-xs">
                  <button
                    onClick={() => {
                      editor.chain().focus().setParagraph().run();
                      setShowHeadingMenu(false);
                    }}
                    className="w-full px-3 py-1.5 text-left hover:bg-slate-50 flex items-center justify-between text-slate-800"
                  >
                    <span>Paragraph</span>
                    {editor.isActive('paragraph') && !editor.isActive('heading') && (
                      <Check className="h-3.5 w-3.5 text-indigo-600" />
                    )}
                  </button>
                  <button
                    onClick={() => {
                      editor.chain().focus().toggleHeading({ level: 1 }).run();
                      setShowHeadingMenu(false);
                    }}
                    className="w-full px-3 py-1.5 text-left hover:bg-slate-50 flex items-center justify-between text-slate-800 font-bold"
                  >
                    <span>Heading 1</span>
                    {editor.isActive('heading', { level: 1 }) && (
                      <Check className="h-3.5 w-3.5 text-indigo-600" />
                    )}
                  </button>
                  <button
                    onClick={() => {
                      editor.chain().focus().toggleHeading({ level: 2 }).run();
                      setShowHeadingMenu(false);
                    }}
                    className="w-full px-3 py-1.5 text-left hover:bg-slate-50 flex items-center justify-between text-slate-800 font-semibold"
                  >
                    <span>Heading 2</span>
                    {editor.isActive('heading', { level: 2 }) && (
                      <Check className="h-3.5 w-3.5 text-indigo-600" />
                    )}
                  </button>
                  <button
                    onClick={() => {
                      editor.chain().focus().toggleHeading({ level: 3 }).run();
                      setShowHeadingMenu(false);
                    }}
                    className="w-full px-3 py-1.5 text-left hover:bg-slate-50 flex items-center justify-between text-slate-800 font-medium"
                  >
                    <span>Heading 3</span>
                    {editor.isActive('heading', { level: 3 }) && (
                      <Check className="h-3.5 w-3.5 text-indigo-600" />
                    )}
                  </button>
                </div>
              </>
            )}
          </div>

          <div className="h-4 w-px bg-slate-200 mx-1" />

          {/* Inline Marks: Bold, Italic, Underline */}
          <Tooltip content="Bold (Ctrl+B)">
            <button
              onClick={() => editor.chain().focus().toggleBold().run()}
              className={`p-1.5 rounded hover:bg-slate-100 transition-colors ${
                editor.isActive('bold') ? 'bg-slate-100 text-indigo-600 font-bold' : 'text-slate-600'
              }`}
            >
              <Bold className="h-4 w-4" />
            </button>
          </Tooltip>

          <Tooltip content="Italic (Ctrl+I)">
            <button
              onClick={() => editor.chain().focus().toggleItalic().run()}
              className={`p-1.5 rounded hover:bg-slate-100 transition-colors ${
                editor.isActive('italic') ? 'bg-slate-100 text-indigo-600' : 'text-slate-600'
              }`}
            >
              <Italic className="h-4 w-4" />
            </button>
          </Tooltip>

          <Tooltip content="Underline (Ctrl+U)">
            <button
              onClick={() => editor.chain().focus().toggleUnderline().run()}
              className={`p-1.5 rounded hover:bg-slate-100 transition-colors ${
                editor.isActive('underline') ? 'bg-slate-100 text-indigo-600' : 'text-slate-600'
              }`}
            >
              <UnderlineIcon className="h-4 w-4" />
            </button>
          </Tooltip>

          <div className="h-4 w-px bg-slate-200 mx-1" />

          {/* Lists, Quote, Divider, Link */}
          <Tooltip content="Bullet List">
            <button
              onClick={() => editor.chain().focus().toggleBulletList().run()}
              className={`p-1.5 rounded hover:bg-slate-100 transition-colors ${
                editor.isActive('bulletList') ? 'bg-slate-100 text-indigo-600' : 'text-slate-600'
              }`}
            >
              <List className="h-4 w-4" />
            </button>
          </Tooltip>

          <Tooltip content="Ordered List">
            <button
              onClick={() => editor.chain().focus().toggleOrderedList().run()}
              className={`p-1.5 rounded hover:bg-slate-100 transition-colors ${
                editor.isActive('orderedList') ? 'bg-slate-100 text-indigo-600' : 'text-slate-600'
              }`}
            >
              <ListOrdered className="h-4 w-4" />
            </button>
          </Tooltip>

          <Tooltip content="Blockquote">
            <button
              onClick={() => editor.chain().focus().toggleBlockquote().run()}
              className={`p-1.5 rounded hover:bg-slate-100 transition-colors ${
                editor.isActive('blockquote') ? 'bg-slate-100 text-indigo-600' : 'text-slate-600'
              }`}
            >
              <Quote className="h-4 w-4" />
            </button>
          </Tooltip>

          <Tooltip content="Horizontal Divider">
            <button
              onClick={() => editor.chain().focus().setHorizontalRule().run()}
              className="p-1.5 rounded hover:bg-slate-100 transition-colors text-slate-600"
            >
              <Minus className="h-4 w-4" />
            </button>
          </Tooltip>

          <Tooltip content="Hyperlink">
            <button
              onClick={handleLink}
              className={`p-1.5 rounded hover:bg-slate-100 transition-colors ${
                editor.isActive('link') ? 'bg-slate-100 text-indigo-600' : 'text-slate-600'
              }`}
            >
              <LinkIcon className="h-4 w-4" />
            </button>
          </Tooltip>
        </div>
      </div>

      {/* Editor Content Scroll Container with Paper Sheet */}
      <div className="flex-1 overflow-y-auto px-4 py-6 flex justify-center">
        <div className="paper-canvas">
          <EditorContent editor={editor} />
        </div>
      </div>
    </div>
  );
};
