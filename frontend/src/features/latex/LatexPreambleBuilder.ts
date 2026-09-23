import type { DocumentModel, DocumentSettings } from '@/types/document';
import { LatexEscaper } from './LatexEscaper';

export interface PreambleOptions {
  includeTitle?: boolean;
  extraPackages?: string[];
  compiler?: 'xelatex' | 'lualatex' | 'pdflatex';
}

export class LatexPreambleBuilder {
  private documentClass: string = 'article';
  private fontSize: string = '11pt';
  private margin: string = '1in';
  private title: string = '';
  private author: string = '';
  private includeTitle: boolean = true;
  private compiler: 'xelatex' | 'lualatex' | 'pdflatex' = 'pdflatex';
  private packages: Set<string> = new Set();
  private packageOptions: Map<string, string> = new Map();
  private hasImages: boolean = false;

  constructor(compiler: 'xelatex' | 'lualatex' | 'pdflatex' = 'pdflatex') {
    this.compiler = compiler;
  }

  public static fromDocument(doc: DocumentModel, options: PreambleOptions = { includeTitle: true }): LatexPreambleBuilder {
    const compiler = options.compiler || (doc.settings as any)?.compiler || 'pdflatex';
    const builder = new LatexPreambleBuilder(compiler);
    const settings: DocumentSettings = doc.settings || {
      documentClass: 'article',
      fontSize: '11pt',
      paperSize: 'a4paper',
      margins: { top: '1in', bottom: '1in', left: '1in', right: '1in' },
      lineSpacing: 1.5,
      fontFamily: 'Inter',
    };

    builder.setDocumentClass(settings.documentClass || 'article');
    builder.setFontSize(settings.fontSize || '11pt');
    builder.setMargin(settings.margins?.top || '1in');
    builder.setTitle(doc.title || 'Untitled Document');
    builder.setAuthor(doc.metadata?.author || '');
    builder.setIncludeTitle(options.includeTitle ?? true);
    builder.hasImages = doc.blocks?.some((b) => b.type === 'image') ?? false;

    if (options.extraPackages) {
      for (const pkg of options.extraPackages) {
        builder.addPackage(pkg);
      }
    }

    return builder;
  }

  public setDocumentClass(docClass: string): this {
    if (docClass) this.documentClass = docClass;
    return this;
  }

  public setFontSize(fontSize: string): this {
    if (fontSize) this.fontSize = fontSize;
    return this;
  }

  public setMargin(margin: string): this {
    if (margin) this.margin = margin;
    return this;
  }

  public setTitle(title: string): this {
    this.title = title;
    return this;
  }

  public setAuthor(author: string): this {
    this.author = author;
    return this;
  }

  public setIncludeTitle(include: boolean): this {
    this.includeTitle = include;
    return this;
  }

  public setCompiler(compiler: 'xelatex' | 'lualatex' | 'pdflatex'): this {
    this.compiler = compiler;
    return this;
  }

  public addPackage(pkg: string, options?: string): this {
    if (pkg && pkg.trim()) {
      const cleanPkg = pkg.trim();
      this.packages.add(cleanPkg);
      if (options) {
        this.packageOptions.set(cleanPkg, options.trim());
      }
    }
    return this;
  }

  public buildHeader(): string {
    const lines: string[] = [];

    // Document Class
    lines.push(`\\documentclass[${this.fontSize}]{${this.documentClass}}`);
    lines.push('');

    if (this.compiler === 'xelatex' || this.compiler === 'lualatex') {
      // XeLaTeX / LuaLaTeX fontspec architecture
      lines.push('\\usepackage{fontspec}');
      lines.push('\\usepackage{geometry}');
      lines.push('\\usepackage{graphicx}');
      lines.push('\\usepackage{hyperref}');
      lines.push('\\usepackage{enumitem}');
    } else {
      // Standard / pdfLaTeX compatibility
      lines.push('\\usepackage[utf8]{inputenc}');
      lines.push('\\usepackage[T1]{fontenc}');
      if (this.hasImages || this.packages.has('graphicx')) {
        lines.push('\\usepackage{graphicx}');
      }
      lines.push('\\usepackage{hyperref}');
      lines.push('\\usepackage{enumitem}');
      lines.push('\\usepackage{geometry}');
    }

    // Extra user packages
    for (const pkg of this.packages) {
      if (['fontspec', 'geometry', 'graphicx', 'hyperref', 'enumitem', 'inputenc', 'fontenc'].includes(pkg.toLowerCase())) {
        continue;
      }
      const opts = this.packageOptions.get(pkg);
      if (opts) {
        lines.push(`\\usepackage[${opts}]{${pkg}}`);
      } else {
        lines.push(`\\usepackage{${pkg}}`);
      }
    }

    lines.push('');

    // Geometry margins
    lines.push(`\\geometry{margin=${this.margin}}`);
    lines.push('');

    // Title & Author
    if (this.includeTitle) {
      lines.push(`\\title{${LatexEscaper.escape(this.title)}}`);
      if (this.author && this.author.trim()) {
        lines.push(`\\author{${LatexEscaper.escape(this.author)}}`);
      } else {
        lines.push('\\author{}');
      }
      lines.push('\\date{\\today}');
      lines.push('');
    }

    lines.push('\\begin{document}');
    lines.push('');

    if (this.includeTitle) {
      lines.push('\\maketitle');
      lines.push('');
    }

    return lines.join('\n');
  }

  public buildFooter(): string {
    return '\n\\end{document}\n';
  }
}
