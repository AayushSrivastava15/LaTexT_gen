import type { TextNode } from '@/types/document';
import type { LatexContext } from '../LatexContext';
import { LatexEscaper } from '../LatexEscaper';
import type { InlineRenderer } from './InlineRenderer';

export class TextRenderer implements InlineRenderer {
  public render(node: TextNode, context: LatexContext): string {
    return LatexEscaper.escape(node.text);
  }
}
