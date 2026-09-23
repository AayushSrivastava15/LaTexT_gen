import type { TextNode } from '@/types/document';
import type { LatexContext } from '../LatexContext';

export interface InlineRenderer {
  render(node: TextNode, context: LatexContext): string;
}
