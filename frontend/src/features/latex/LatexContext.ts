import type { DocumentSettings } from '@/types/document';

export class LatexContext {
  public settings: DocumentSettings;
  public indentLevel: number;
  public warnings: string[];

  constructor(settings?: Partial<DocumentSettings>) {
    this.settings = {
      documentClass: settings?.documentClass || 'article',
      fontSize: settings?.fontSize || '11pt',
      paperSize: settings?.paperSize || 'a4paper',
      margins: settings?.margins || {
        top: '1in',
        bottom: '1in',
        left: '1in',
        right: '1in',
      },
      lineSpacing: settings?.lineSpacing || 1.5,
      fontFamily: settings?.fontFamily || 'Inter',
    };
    this.indentLevel = 0;
    this.warnings = [];
  }

  public indent(extra: number = 0): string {
    const total = Math.max(0, this.indentLevel + extra);
    return '    '.repeat(total);
  }

  public addWarning(warning: string): void {
    if (!this.warnings.includes(warning)) {
      this.warnings.push(warning);
    }
  }

  public cloneWithIndent(delta: number = 1): LatexContext {
    const next = new LatexContext(this.settings);
    next.indentLevel = this.indentLevel + delta;
    next.warnings = this.warnings;
    return next;
  }
}
