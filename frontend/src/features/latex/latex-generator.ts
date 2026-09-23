import type { DocumentModel, CanonicalDocument } from '@/types/document';
import { LatexGenerator } from './LatexGenerator';
import { LatexEscaper } from './LatexEscaper';

export function escapeLatex(text: string): string {
  return LatexEscaper.escape(text);
}

export function generateLatexFromDocument(
  doc: DocumentModel | CanonicalDocument,
  options: { includePreamble?: boolean } = { includePreamble: true }
): string {
  return LatexGenerator.generate(doc as DocumentModel, options).latexSource;
}
