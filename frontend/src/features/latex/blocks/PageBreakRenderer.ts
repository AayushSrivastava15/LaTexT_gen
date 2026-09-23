import type { PageBreakBlock } from '@/types/document';
import type { LatexContext } from '../LatexContext';
import type { BlockRenderer } from './BlockRenderer';

export class PageBreakRenderer implements BlockRenderer<PageBreakBlock> {
  public render(block: PageBreakBlock, context: LatexContext): string {
    const indent = context.indent();
    return `${indent}\\newpage`;
  }
}
