import { Extension } from '@tiptap/core';
import { Plugin, PluginKey } from '@tiptap/pm/state';
import { Decoration, DecorationSet } from '@tiptap/pm/view';
import Document from '@tiptap/extension-document';
import Paragraph from '@tiptap/extension-paragraph';
import Text from '@tiptap/extension-text';
import Heading from '@tiptap/extension-heading';
import Bold from '@tiptap/extension-bold';
import Italic from '@tiptap/extension-italic';
import Underline from '@tiptap/extension-underline';
import BulletList from '@tiptap/extension-bullet-list';
import OrderedList from '@tiptap/extension-ordered-list';
import ListItem from '@tiptap/extension-list-item';
import Blockquote from '@tiptap/extension-blockquote';
import HorizontalRule from '@tiptap/extension-horizontal-rule';
import Link from '@tiptap/extension-link';
import TextAlign from '@tiptap/extension-text-align';
import History from '@tiptap/extension-history';

/**
 * Lightweight contextual placeholder extension for empty document/heading/paragraph blocks.
 * Works cleanly with Tiptap v3 without extra external package installs.
 */
const SmartPlaceholder = Extension.create({
  name: 'smartPlaceholder',

  addProseMirrorPlugins() {
    return [
      new Plugin({
        key: new PluginKey('smartPlaceholder'),
        props: {
          decorations: ({ doc, selection }) => {
            const decorations: Decoration[] = [];
            const isDocEmpty = doc.childCount === 1 && doc.firstChild?.isTextblock && doc.firstChild.content.size === 0;
            const { $from } = selection;

            doc.descendants((node, pos) => {
              if (!node.isTextblock || node.content.size > 0) {
                return;
              }

              const isFocusedNode =
                $from.pos >= pos && $from.pos <= pos + node.nodeSize;

              let placeholder = '';
              if (node.type.name === 'heading') {
                const level = node.attrs?.level || 1;
                if (level === 1) placeholder = 'Document title or main heading...';
                else if (level === 2) placeholder = 'Section heading...';
                else placeholder = 'Subsection heading...';
              } else if (node.type.name === 'paragraph' && (isDocEmpty || isFocusedNode)) {
                placeholder = isDocEmpty
                  ? 'Start typing your document, or format with the toolbar above...'
                  : 'Type text or add formatting...';
              }

              if (placeholder) {
                decorations.push(
                  Decoration.node(pos, pos + node.nodeSize, {
                    class: 'is-editor-empty',
                    'data-placeholder': placeholder,
                  })
                );
              }
            });

            return DecorationSet.create(doc, decorations);
          },
        },
      }),
    ];
  },
});

/**
 * Predictable, minimal Tiptap extensions configuration.
 * Only the required nodes and marks are registered.
 */
export function getTiptapExtensions() {
  return [
    Document,
    Paragraph,
    Text,
    Heading.configure({
      levels: [1, 2, 3],
    }),
    Bold,
    Italic,
    Underline,
    BulletList.configure({
      HTMLAttributes: {
        class: 'tiptap-bullet-list',
      },
    }),
    OrderedList.configure({
      HTMLAttributes: {
        class: 'tiptap-ordered-list',
      },
    }),
    ListItem,
    Blockquote.configure({
      HTMLAttributes: {
        class: 'tiptap-blockquote',
      },
    }),
    HorizontalRule.configure({
      HTMLAttributes: {
        class: 'tiptap-hr',
      },
    }),
    Link.configure({
      openOnClick: false,
      HTMLAttributes: {
        class: 'text-indigo-600 underline cursor-pointer',
      },
    }),
    TextAlign.configure({
      types: ['heading', 'paragraph'],
    }),
    History,
    SmartPlaceholder,
  ];
}
