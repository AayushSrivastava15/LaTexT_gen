import type { QuoteBlock } from '@/types/document';
import type { LatexContext } from '../LatexContext';
import { MarkRenderer } from '../inline/MarkRenderer';
import type { BlockRenderer } from './BlockRenderer';

export class QuoteRenderer implements BlockRenderer<QuoteBlock> {
  public render(block: QuoteBlock, context: LatexContext): string {
    const text = MarkRenderer.renderNodes(block.content, context).trim();
    const indent = context.indent();
    const contentIndent = context.indent(1);

    if (!text) return '';

    return `${indent}\\begin{quote}\n${contentIndent}${text}\n${indent}\\end{quote}`;
  }
}
