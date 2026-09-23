import type { Block } from '@/types/document';
import type { LatexContext } from '../LatexContext';

export interface BlockRenderer<T extends Block = Block> {
  render(block: T, context: LatexContext): string;
}
