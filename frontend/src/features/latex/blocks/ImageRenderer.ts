import type { ImageBlock } from '@/types/document';
import type { LatexContext } from '../LatexContext';
import type { BlockRenderer } from './BlockRenderer';

export class ImageRenderer implements BlockRenderer<ImageBlock> {
  public render(block: ImageBlock, context: LatexContext): string {
    const indent = context.indent();
    const target = block.url || block.assetId || 'image';
    return `${indent}\\begin{center}\n${indent}    \\includegraphics[width=0.8\\linewidth]{${target}}\n${indent}\\end{center}`;
  }
}
