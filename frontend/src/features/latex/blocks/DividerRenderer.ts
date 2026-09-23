import type { DividerBlock } from '@/types/document';
import type { LatexContext } from '../LatexContext';
import type { BlockRenderer } from './BlockRenderer';

export class DividerRenderer implements BlockRenderer<DividerBlock> {
  public render(block: DividerBlock, context: LatexContext): string {
    const indent = context.indent();
    return `${indent}\\hrule`;
  }
}
