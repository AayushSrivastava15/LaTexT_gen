import type { BulletListBlock, OrderedListBlock, ListItemNode } from '@/types/document';
import type { LatexContext } from '../LatexContext';
import { MarkRenderer } from '../inline/MarkRenderer';
import type { BlockRenderer } from './BlockRenderer';

export class ListRenderer implements BlockRenderer<BulletListBlock | OrderedListBlock> {
  public render(block: BulletListBlock | OrderedListBlock, context: LatexContext): string {
    const isOrdered = block.type === 'orderedList';
    const env = isOrdered ? 'enumerate' : 'itemize';
    const indent = context.indent();
    const itemIndent = context.indent(1);

    const lines: string[] = [];

    // Optional start attribute for ordered list
    if (isOrdered && block.start && block.start !== 1) {
      lines.push(`${indent}\\begin{${env}}[start=${block.start}]`);
    } else {
      lines.push(`${indent}\\begin{${env}}`);
    }

    if (Array.isArray(block.items) && block.items.length > 0) {
      for (const item of block.items) {
        this.renderListItem(item, context, lines, itemIndent);
      }
    }

    lines.push(`${indent}\\end{${env}}`);

    return lines.join('\n');
  }

  private renderListItem(
    item: ListItemNode,
    context: LatexContext,
    lines: string[],
    itemIndent: string
  ): void {
    const text = MarkRenderer.renderNodes(item.content, context).trim();

    if (item.nestedList) {
      lines.push(`${itemIndent}\\item ${text}`);
      const nextContext = context.cloneWithIndent(1);
      const nestedOutput = this.render(item.nestedList, nextContext);
      lines.push(nestedOutput);
    } else {
      lines.push(`${itemIndent}\\item ${text}`);
    }
  }
}
