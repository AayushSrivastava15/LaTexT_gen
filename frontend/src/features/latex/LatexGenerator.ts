import type { DocumentModel, Block, ConversionResult } from '@/types/document';
import { LatexContext } from './LatexContext';
import { PreambleRenderer } from './PreambleRenderer';
import { ResumeTemplateGenerator } from './templates/ResumeTemplateGenerator';
import { ParagraphRenderer } from './blocks/ParagraphRenderer';
import { HeadingRenderer } from './blocks/HeadingRenderer';
import { ListRenderer } from './blocks/ListRenderer';
import { QuoteRenderer } from './blocks/QuoteRenderer';
import { DividerRenderer } from './blocks/DividerRenderer';
import { ImageRenderer } from './blocks/ImageRenderer';
import { PageBreakRenderer } from './blocks/PageBreakRenderer';
import type { BlockRenderer } from './blocks/BlockRenderer';

export interface GenerateOptions {
  includePreamble?: boolean;
  includeTitle?: boolean;
}

export class LatexGenerator {
  private static blockRenderers: Map<string, BlockRenderer<any>> = new Map<string, BlockRenderer<any>>([
    ['paragraph', new ParagraphRenderer() as BlockRenderer<any>],
    ['heading', new HeadingRenderer() as BlockRenderer<any>],
    ['bulletList', new ListRenderer() as BlockRenderer<any>],
    ['orderedList', new ListRenderer() as BlockRenderer<any>],
    ['quote', new QuoteRenderer() as BlockRenderer<any>],
    ['divider', new DividerRenderer() as BlockRenderer<any>],
    ['image', new ImageRenderer() as BlockRenderer<any>],
    ['pageBreak', new PageBreakRenderer() as BlockRenderer<any>],
  ]);

  /**
   * Registers a custom block renderer (extensibility for Part 3: equations, tables, citations).
   */
  public static registerRenderer(type: string, renderer: BlockRenderer<any>): void {
    this.blockRenderers.set(type, renderer);
  }

  /**
   * Generates a complete LaTeX document from a Canonical DocumentModel.
   * Returns formatted LaTeX source and any collected warnings.
   */
  public static generate(
    doc: DocumentModel,
    options: GenerateOptions = { includePreamble: true, includeTitle: false }
  ): ConversionResult {
    // If this is a resume template and full document is requested, use dedicated ATS resume template
    if (options.includePreamble !== false && ResumeTemplateGenerator.isResumeDocument(doc)) {
      return ResumeTemplateGenerator.generate(doc);
    }

    const context = new LatexContext(doc.settings);
    const renderedBlocks: string[] = [];

    if (Array.isArray(doc.blocks)) {
      for (const block of doc.blocks) {
        if (!block || !block.type) continue;

        const renderer = this.blockRenderers.get(block.type);
        if (renderer) {
          const rendered = renderer.render(block, context);
          if (rendered && rendered.trim()) {
            renderedBlocks.push(rendered);
          }
        } else {
          context.addWarning(`Unsupported block type: ${block.type}`);
        }
      }
    }

    // Join blocks with clean double newlines (standard human-readable LaTeX spacing)
    const bodyContent = renderedBlocks.join('\n\n');

    let latexSource: string;

    if (options.includePreamble) {
      const header = PreambleRenderer.renderHeader(doc, { includeTitle: options.includeTitle });
      const footer = PreambleRenderer.renderFooter();
      latexSource = `${header}${bodyContent ? bodyContent + '\n' : ''}${footer}`;
    } else {
      latexSource = bodyContent;
    }

    return {
      latexSource,
      warnings: context.warnings,
    };
  }
}
