import type { DocumentModel } from '@/types/document';
import { LatexPreambleBuilder, type PreambleOptions } from './LatexPreambleBuilder';

export type { PreambleOptions };

export class PreambleRenderer {
  public static renderHeader(doc: DocumentModel, options: PreambleOptions = { includeTitle: true }): string {
    return LatexPreambleBuilder.fromDocument(doc, options).buildHeader();
  }

  public static renderFooter(): string {
    return '\n\\end{document}\n';
  }
}
