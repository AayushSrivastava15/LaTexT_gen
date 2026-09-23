import type { ParagraphBlock } from '@/types/document';
import type { LatexContext } from '../LatexContext';
import { MarkRenderer } from '../inline/MarkRenderer';
import type { BlockRenderer } from './BlockRenderer';

export class ParagraphRenderer implements BlockRenderer<ParagraphBlock> {
  public render(block: ParagraphBlock, context: LatexContext): string {
    const text = MarkRenderer.renderNodes(block.content, context).trim();

    // If completely empty, return empty string (avoid extraneous blank lines)
    if (!text) {
      return '';
    }

    const indent = context.indent();

    if (block.align === 'center') {
      return `${indent}\\begin{center}\n${indent}    ${text}\n${indent}\\end{center}`;
    }

    if (block.align === 'right') {
      return `${indent}\\begin{flushright}\n${indent}    ${text}\n${indent}\\end{flushright}`;
    }

    return `${indent}${text}`;
  }
}
