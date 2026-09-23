import type { TextNode } from '@/types/document';
import type { LatexContext } from '../LatexContext';
import { LatexEscaper } from '../LatexEscaper';
import { BoldRenderer } from './BoldRenderer';
import { ItalicRenderer } from './ItalicRenderer';
import { UnderlineRenderer } from './UnderlineRenderer';
import { LinkRenderer } from './LinkRenderer';

export class MarkRenderer {
  /**
   * Renders a single TextNode with all of its active marks applied deterministically.
   * E.g. bold + italic => \textbf{\textit{text}}
   */
  public static render(node: TextNode, context: LatexContext): string {
    if (!node || node.text === undefined || node.text === null) return '';

    // First, escape user content safely
    let output = LatexEscaper.escape(node.text);
    if (!output && node.text === '') return '';

    if (!node.marks || node.marks.length === 0) {
      return output;
    }

    // Check presence of marks
    const hasBold = node.marks.some((m) => m.type === 'bold');
    const hasItalic = node.marks.some((m) => m.type === 'italic');
    const hasUnderline = node.marks.some((m) => m.type === 'underline');
    const linkMark = node.marks.find((m) => m.type === 'link') as
      | { type: 'link'; href?: string; attrs?: { href?: string } }
      | undefined;
    const linkHref = linkMark?.href || linkMark?.attrs?.href;

    // Apply formatting innermost to outermost
    // Underline innermost (if any)
    if (hasUnderline) {
      output = UnderlineRenderer.wrap(output);
    }

    // Italic next
    if (hasItalic) {
      output = ItalicRenderer.wrap(output);
    }

    // Bold outermost of formatting
    if (hasBold) {
      output = BoldRenderer.wrap(output);
    }

    // Link wrapping all text formatting
    if (linkHref) {
      output = LinkRenderer.wrap(output, linkHref);
    }

    return output;
  }

  /**
   * Renders an array of TextNode elements into an inline LaTeX string.
   */
  public static renderNodes(nodes: TextNode[], context: LatexContext): string {
    if (!Array.isArray(nodes) || nodes.length === 0) return '';
    return nodes.map((node) => this.render(node, context)).join('');
  }
}
