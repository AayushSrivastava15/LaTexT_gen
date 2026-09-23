import type {
  DocumentModel,
  Block,
  ParagraphBlock,
  HeadingBlock,
  BulletListBlock,
  OrderedListBlock,
  QuoteBlock,
  DividerBlock,
  ListItemNode,
  TextNode,
  InlineMark,
  DocumentSettings,
  DocumentMetadata,
} from '@/types/document';

export interface MapResult {
  blocks: Block[];
  warnings: string[];
}

export class TiptapDocumentMapper {
  private static generateId(prefix: string = 'b'): string {
    return `${prefix}_${Math.random().toString(36).substring(2, 9)}_${Date.now().toString(36).substring(4)}`;
  }

  /**
   * Maps raw Tiptap JSON document structure to Canonical DocumentModel blocks.
   * Collects warnings for unknown nodes and preserves text, ordering, and mark combinations.
   */
  public static map(tiptapJson: any): MapResult {
    const warnings: string[] = [];
    const blocks: Block[] = [];

    if (!tiptapJson || typeof tiptapJson !== 'object') {
      return { blocks, warnings };
    }

    const content = Array.isArray(tiptapJson.content) ? tiptapJson.content : [];

    for (const node of content) {
      if (!node || typeof node !== 'object') continue;

      try {
        const block = this.mapBlockNode(node, warnings);
        if (block) {
          blocks.push(block);
        }
      } catch (err: any) {
        warnings.push(`Error parsing node (${node.type}): ${err.message || String(err)}`);
      }
    }

    return { blocks, warnings };
  }

  /**
   * Constructs a full DocumentModel from Tiptap JSON.
   */
  public static toDocumentModel(
    tiptapJson: any,
    title: string = 'Untitled Document',
    existingDoc?: Partial<DocumentModel>
  ): DocumentModel {
    const { blocks } = this.map(tiptapJson);
    return {
      id: existingDoc?.id || this.generateId('doc'),
      title: title || existingDoc?.title || 'Untitled Document',
      version: (existingDoc?.version || 0) + 1,
      metadata: existingDoc?.metadata || {
        createdAt: new Date().toISOString(),
        updatedAt: new Date().toISOString(),
      },
      settings: existingDoc?.settings || {
        documentClass: 'article',
        fontSize: '11pt',
        paperSize: 'a4paper',
        margins: { top: '1in', bottom: '1in', left: '1in', right: '1in' },
        lineSpacing: 1.5,
        fontFamily: 'Inter',
      },
      blocks,
    };
  }

  /**
   * Maps an individual top-level ProseMirror/Tiptap node to a Canonical Block.
   */
  private static mapBlockNode(node: any, warnings: string[]): Block | null {
    const id = this.generateId();

    switch (node.type) {
      case 'heading': {
        const rawLevel = node.attrs?.level;
        const level: 1 | 2 | 3 = rawLevel === 2 ? 2 : rawLevel === 3 ? 3 : 1;
        const content = this.mapInlineNodes(node.content, warnings);
        const headingBlock: HeadingBlock = {
          id,
          type: 'heading',
          level,
          content,
        };
        return headingBlock;
      }

      case 'paragraph': {
        const align = node.attrs?.textAlign as ('left' | 'center' | 'right' | 'justify') | undefined;
        const content = this.mapInlineNodes(node.content, warnings);
        const paragraphBlock: ParagraphBlock = {
          id,
          type: 'paragraph',
          align,
          content,
        };
        return paragraphBlock;
      }

      case 'bulletList': {
        const items = this.mapListItems(node.content, warnings);
        const bulletListBlock: BulletListBlock = {
          id,
          type: 'bulletList',
          items,
        };
        return bulletListBlock;
      }

      case 'orderedList': {
        const start = typeof node.attrs?.start === 'number' ? node.attrs.start : 1;
        const items = this.mapListItems(node.content, warnings);
        const orderedListBlock: OrderedListBlock = {
          id,
          type: 'orderedList',
          start,
          items,
        };
        return orderedListBlock;
      }

      case 'blockquote': {
        // Blockquote in Tiptap can contain paragraphs or inline content
        const inlineContent: TextNode[] = [];
        if (Array.isArray(node.content)) {
          for (const child of node.content) {
            if (child.type === 'paragraph' && Array.isArray(child.content)) {
              inlineContent.push(...this.mapInlineNodes(child.content, warnings));
            } else if (child.type === 'text') {
              inlineContent.push(...this.mapInlineNodes([child], warnings));
            }
          }
        }
        const quoteBlock: QuoteBlock = {
          id,
          type: 'quote',
          content: inlineContent,
        };
        return quoteBlock;
      }

      case 'horizontalRule': {
        const dividerBlock: DividerBlock = {
          id,
          type: 'divider',
        };
        return dividerBlock;
      }

      default: {
        warnings.push(`Unsupported node: ${node.type}`);
        // Fallback: if it has content, extract text nodes gracefully
        if (Array.isArray(node.content)) {
          const content = this.mapInlineNodes(node.content, warnings);
          if (content.length > 0) {
            return {
              id,
              type: 'paragraph',
              content,
            };
          }
        }
        return null;
      }
    }
  }

  /**
   * Maps list items, supporting text content and nested lists.
   */
  private static mapListItems(content: any[], warnings: string[]): ListItemNode[] {
    if (!Array.isArray(content)) return [];
    const items: ListItemNode[] = [];

    for (const itemNode of content) {
      if (itemNode.type !== 'listItem') {
        warnings.push(`Expected listItem node, found: ${itemNode.type}`);
        continue;
      }

      const itemId = this.generateId('li');
      const inlineContent: TextNode[] = [];
      let nestedList: BulletListBlock | OrderedListBlock | undefined = undefined;

      if (Array.isArray(itemNode.content)) {
        for (const child of itemNode.content) {
          if (child.type === 'paragraph') {
            inlineContent.push(...this.mapInlineNodes(child.content, warnings));
          } else if (child.type === 'bulletList' || child.type === 'orderedList') {
            const nested = this.mapBlockNode(child, warnings);
            if (nested && (nested.type === 'bulletList' || nested.type === 'orderedList')) {
              nestedList = nested;
            }
          } else if (child.type === 'text') {
            inlineContent.push(...this.mapInlineNodes([child], warnings));
          }
        }
      }

      items.push({
        id: itemId,
        content: inlineContent,
        nestedList,
      });
    }

    return items;
  }

  /**
   * Maps inline nodes, preserving text, ordering, and mark combinations.
   */
  private static mapInlineNodes(nodes: any[], warnings: string[]): TextNode[] {
    if (!Array.isArray(nodes)) return [];
    const textNodes: TextNode[] = [];

    for (const node of nodes) {
      if (!node) continue;

      if (node.type === 'text') {
        const text = node.text || '';
        const marks = this.mapMarks(node.marks, warnings);
        textNodes.push({
          text,
          marks: marks.length > 0 ? marks : undefined,
        });
      } else if (node.type === 'hardBreak') {
        textNodes.push({
          text: '\n',
        });
      } else {
        warnings.push(`Unsupported inline element: ${node.type}`);
      }
    }

    return textNodes;
  }

  /**
   * Maps formatting marks on an inline text node.
   * Preserves combinations (e.g. bold + italic + underline).
   */
  private static mapMarks(marks: any[], warnings: string[]): InlineMark[] {
    if (!Array.isArray(marks) || marks.length === 0) return [];
    const result: InlineMark[] = [];

    for (const mark of marks) {
      if (!mark || typeof mark !== 'object') continue;

      switch (mark.type) {
        case 'bold':
          result.push({ type: 'bold' });
          break;
        case 'italic':
          result.push({ type: 'italic' });
          break;
        case 'underline':
          result.push({ type: 'underline' });
          break;
        case 'link':
          result.push({
            type: 'link',
            href: mark.attrs?.href || '',
            title: mark.attrs?.title,
          });
          break;
        default:
          warnings.push(`Unsupported mark: ${mark.type}`);
          break;
      }
    }

    return result;
  }

  /**
   * Converts a DocumentModel to Tiptap ProseMirror JSON.
   */
  public static toTiptapJson(doc: DocumentModel): any {
    const content: any[] = [];

    for (const block of doc.blocks) {
      switch (block.type) {
        case 'heading': {
          content.push({
            type: 'heading',
            attrs: { level: block.level },
            content: this.textNodesToTiptapContent(block.content),
          });
          break;
        }

        case 'paragraph': {
          content.push({
            type: 'paragraph',
            attrs: block.align ? { textAlign: block.align } : {},
            content: this.textNodesToTiptapContent(block.content),
          });
          break;
        }

        case 'bulletList':
        case 'orderedList': {
          const listType = block.type === 'orderedList' ? 'orderedList' : 'bulletList';
          const items = block.items.map((item) => {
            const itemContent: any[] = [
              {
                type: 'paragraph',
                content: this.textNodesToTiptapContent(item.content),
              },
            ];

            if (item.nestedList) {
              const nestedType = item.nestedList.type === 'orderedList' ? 'orderedList' : 'bulletList';
              itemContent.push({
                type: nestedType,
                content: item.nestedList.items.map((nestedItem) => ({
                  type: 'listItem',
                  content: [
                    {
                      type: 'paragraph',
                      content: this.textNodesToTiptapContent(nestedItem.content),
                    },
                  ],
                })),
              });
            }

            return {
              type: 'listItem',
              content: itemContent,
            };
          });

          content.push({
            type: listType,
            attrs: block.type === 'orderedList' && block.start ? { start: block.start } : {},
            content: items,
          });
          break;
        }

        case 'quote': {
          content.push({
            type: 'blockquote',
            content: [
              {
                type: 'paragraph',
                content: this.textNodesToTiptapContent(block.content),
              },
            ],
          });
          break;
        }

        case 'divider': {
          content.push({
            type: 'horizontalRule',
          });
          break;
        }

        case 'pageBreak': {
          content.push({
            type: 'horizontalRule',
          });
          break;
        }

        case 'image': {
          content.push({
            type: 'paragraph',
            attrs: { textAlign: 'center' },
            content: [{ type: 'text', text: `[Image: ${block.altText || block.caption || 'Extracted Image'}]` }],
          });
          break;
        }
      }
    }

    return {
      type: 'doc',
      content: content.length > 0 ? content : [{ type: 'paragraph', content: [] }],
    };
  }

  private static textNodesToTiptapContent(nodes: TextNode[]): any[] {
    if (!Array.isArray(nodes) || nodes.length === 0) return [];

    return nodes.map((node) => {
      const tiptapNode: any = {
        type: 'text',
        text: node.text,
      };

      if (node.marks && node.marks.length > 0) {
        tiptapNode.marks = node.marks.map((mark) => {
          if (mark.type === 'link') {
            return {
              type: 'link',
              attrs: {
                href: mark.href,
                title: mark.title,
              },
            };
          }
          return { type: mark.type };
        });
      }

      return tiptapNode;
    });
  }
}
