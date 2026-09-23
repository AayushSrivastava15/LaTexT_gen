import type { DocumentModel, Block, InlineSpan } from '@/types/document';
import { LatexEscaper } from '../LatexEscaper';
import { MarkRenderer } from '../inline/MarkRenderer';
import { LatexContext } from '../LatexContext';

export class ResumeTemplateGenerator {
  public static isResumeDocument(doc: DocumentModel): boolean {
    const templateId = (doc.templateId || '').toLowerCase();
    const docClass = (doc.settings?.documentClass || '').toLowerCase();

    return templateId.includes('resume') || docClass.includes('resume');
  }

  public static generate(doc: DocumentModel): { latexSource: string; warnings: string[] } {
    const context = new LatexContext(doc.settings);
    const lines: string[] = [];

    // 1. Preamble for Professional ATS Resume
    lines.push('\\documentclass[11pt,a4paper]{article}');
    lines.push('');
    lines.push('\\usepackage{fontspec}');
    lines.push('\\usepackage{geometry}');
    lines.push('\\geometry{margin=0.75in}');
    lines.push('\\usepackage{hyperref}');
    lines.push('\\usepackage{enumitem}');
    lines.push('\\usepackage{titlesec}');
    lines.push('');
    lines.push('% Clean hyperref styling');
    lines.push('\\hypersetup{');
    lines.push('    colorlinks=true,');
    lines.push('    linkcolor=blue,');
    lines.push('    urlcolor=blue');
    lines.push('}');
    lines.push('');
    lines.push('% Professional resume section format with dividing rule');
    lines.push('\\titleformat{\\section}{\\large\\bfseries\\uppercase}{}{0em}{}[\\titlerule]');
    lines.push('\\titlespacing{\\section}{0pt}{12pt}{4pt}');
    lines.push('\\titleformat{\\subsection}{\\bfseries}{}{0em}{}');
    lines.push('\\titlespacing{\\subsection}{0pt}{6pt}{2pt}');
    lines.push('');
    lines.push('% Tight ATS-friendly bullet spacing');
    lines.push('\\setlist[itemize]{leftmargin=*,noitemsep,topsep=2pt,partopsep=0pt}');
    lines.push('\\setlength{\\parindent}{0pt}');
    lines.push('\\setlength{\\parskip}{3pt}');
    lines.push('');
    lines.push('\\begin{document}');
    lines.push('');

    // 2. Parse Blocks
    const blocks = Array.isArray(doc.blocks) ? doc.blocks : [];
    let isFirstHeading = true;

    for (let i = 0; i < blocks.length; i++) {
      const block = blocks[i];
      if (!block || !block.type) continue;

      switch (block.type) {
        case 'heading': {
          const text = MarkRenderer.renderNodes(block.content, context).trim();
          if (isFirstHeading && block.level === 1) {
            // Candidate Name Header
            lines.push(`\\begin{center}{\\LARGE\\bfseries ${text}}\\end{center}`);
            lines.push('');
            isFirstHeading = false;
          } else if (block.level === 1) {
            lines.push(`\\section*{${text}}`);
            lines.push('');
          } else if (block.level === 2) {
            lines.push(`\\section*{${text}}`);
            lines.push('');
          } else {
            lines.push(`\\subsection*{${text}}`);
            lines.push('');
          }
          break;
        }

        case 'paragraph': {
          const text = MarkRenderer.renderNodes(block.content, context).trim();
          if (!text) break;

          // If this is the contact bar directly after name or centered paragraph
          if (block.align === 'center' || (i === 1 && isFirstHeading === false)) {
            lines.push(`\\begin{center}\\small ${text}\\end{center}`);
            lines.push('');
          } else {
            lines.push(`${text}`);
            lines.push('');
          }
          break;
        }

        case 'bulletList':
        case 'orderedList': {
          const isOrdered = block.type === 'orderedList';
          const env = isOrdered ? 'enumerate' : 'itemize';
          lines.push(`\\begin{${env}}`);
          if (block.items) {
            for (const item of block.items) {
              const itemText = MarkRenderer.renderNodes(item.content, context).trim();
              lines.push(`    \\item ${itemText}`);
            }
          }
          lines.push(`\\end{${env}}`);
          lines.push('');
          break;
        }

        case 'divider': {
          // In resume layout with \titlerule, divider acts as subtle spacing
          lines.push('\\vspace{4pt}');
          lines.push('');
          break;
        }

        case 'pageBreak': {
          lines.push('\\newpage');
          lines.push('');
          break;
        }

        default:
          break;
      }
    }

    lines.push('\\end{document}');
    lines.push('');

    return {
      latexSource: lines.join('\n'),
      warnings: context.warnings,
    };
  }
}
