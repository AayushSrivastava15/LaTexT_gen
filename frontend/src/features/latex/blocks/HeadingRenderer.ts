import type { HeadingBlock } from '@/types/document';
import type { LatexContext } from '../LatexContext';
import { MarkRenderer } from '../inline/MarkRenderer';
import type { BlockRenderer } from './BlockRenderer';

export class HeadingRenderer implements BlockRenderer<HeadingBlock> {
  public render(block: HeadingBlock, context: LatexContext): string {
    const text = MarkRenderer.renderNodes(block.content, context).trim();
    const indent = context.indent();

    switch (block.level) {
      case 1:
        return `${indent}\\section{${text}}`;
      case 2:
        return `${indent}\\subsection{${text}}`;
      case 3:
        return `${indent}\\subsubsection{${text}}`;
      default:
        return `${indent}\\section{${text}}`;
    }
  }
}
