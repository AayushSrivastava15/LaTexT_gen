import { describe, it, expect } from 'vitest';
import { LatexGenerator } from '../features/latex/LatexGenerator';
import { LatexEscaper } from '../features/latex/LatexEscaper';
import { TiptapDocumentMapper } from '../lib/editor/tiptap-document-mapper';
import type { DocumentModel, Block } from '../types/document';
import * as fs from 'fs';
import * as path from 'path';

function createTestDoc(blocks: Block[]): DocumentModel {
  return {
    id: 'test-doc-id',
    title: 'Test Document',
    version: 1,
    metadata: {
      author: 'Test Author',
      createdAt: '2026-09-23T00:00:00Z',
      updatedAt: '2026-09-23T00:00:00Z',
    },
    settings: {
      documentClass: 'article',
      fontSize: '11pt',
      paperSize: 'a4paper',
      margins: { top: '1in', bottom: '1in', left: '1in', right: '1in' },
      lineSpacing: 1.5,
      fontFamily: 'Inter',
    },
    blocks,
  };
}

describe('LatexEscaper', () => {
  it('escapes reserved characters properly: %, &, $, #, _, {, }, ~, ^, \\', () => {
    expect(LatexEscaper.escape('100%')).toBe('100\\%');
    expect(LatexEscaper.escape('A & B')).toBe('A \\& B');
    expect(LatexEscaper.escape('$500')).toBe('\\$500');
    expect(LatexEscaper.escape('Item #42')).toBe('Item \\#42');
    expect(LatexEscaper.escape('my_var_name')).toBe('my\\_var\\_name');
    expect(LatexEscaper.escape('{braces}')).toBe('\\{braces\\}');
    expect(LatexEscaper.escape('~tilde')).toBe('\\textasciitilde{}tilde');
    expect(LatexEscaper.escape('pow^2')).toBe('pow\\textasciicircum{}2');
    expect(LatexEscaper.escape('C:\\Users\\Test')).toBe('C:\\textbackslash{}Users\\textbackslash{}Test');
  });

  it('escapes URLs safely for \\href', () => {
    expect(LatexEscaper.escapeUrl('https://example.com/path?foo=1&bar=2#sec')).toBe(
      'https://example.com/path?foo=1\\&bar=2\\#sec'
    );
  });
});

describe('LatexGenerator - Unit Tests (14 Required Cases)', () => {
  it('Case 1: renders a plain paragraph', () => {
    const doc = createTestDoc([
      {
        id: 'p1',
        type: 'paragraph',
        content: [{ text: 'This is a simple plain text paragraph.' }],
      },
    ]);
    const result = LatexGenerator.generate(doc, { includePreamble: false });
    expect(result.latexSource).toBe('This is a simple plain text paragraph.');
    expect(result.warnings).toHaveLength(0);
  });

  it('Case 2: renders heading level 1 as \\section', () => {
    const doc = createTestDoc([
      {
        id: 'h1',
        type: 'heading',
        level: 1,
        content: [{ text: 'Main Heading' }],
      },
    ]);
    const result = LatexGenerator.generate(doc, { includePreamble: false });
    expect(result.latexSource).toBe('\\section{Main Heading}');
  });

  it('Case 3: renders heading level 2 as \\subsection', () => {
    const doc = createTestDoc([
      {
        id: 'h2',
        type: 'heading',
        level: 2,
        content: [{ text: 'Sub Heading' }],
      },
    ]);
    const result = LatexGenerator.generate(doc, { includePreamble: false });
    expect(result.latexSource).toBe('\\subsection{Sub Heading}');
  });

  it('Case 4: renders heading level 3 as \\subsubsection', () => {
    const doc = createTestDoc([
      {
        id: 'h3',
        type: 'heading',
        level: 3,
        content: [{ text: 'Sub Sub Heading' }],
      },
    ]);
    const result = LatexGenerator.generate(doc, { includePreamble: false });
    expect(result.latexSource).toBe('\\subsubsection{Sub Sub Heading}');
  });

  it('Case 5: renders bold inline text as \\textbf{...}', () => {
    const doc = createTestDoc([
      {
        id: 'p-bold',
        type: 'paragraph',
        content: [
          { text: 'Normal and ' },
          { text: 'bold text', marks: [{ type: 'bold' }] },
        ],
      },
    ]);
    const result = LatexGenerator.generate(doc, { includePreamble: false });
    expect(result.latexSource).toBe('Normal and \\textbf{bold text}');
  });

  it('Case 6: renders italic inline text as \\textit{...}', () => {
    const doc = createTestDoc([
      {
        id: 'p-italic',
        type: 'paragraph',
        content: [
          { text: 'Normal and ' },
          { text: 'italic text', marks: [{ type: 'italic' }] },
        ],
      },
    ]);
    const result = LatexGenerator.generate(doc, { includePreamble: false });
    expect(result.latexSource).toBe('Normal and \\textit{italic text}');
  });

  it('Case 7: renders underline inline text as \\underline{...}', () => {
    const doc = createTestDoc([
      {
        id: 'p-under',
        type: 'paragraph',
        content: [
          { text: 'Normal and ' },
          { text: 'underlined text', marks: [{ type: 'underline' }] },
        ],
      },
    ]);
    const result = LatexGenerator.generate(doc, { includePreamble: false });
    expect(result.latexSource).toBe('Normal and \\underline{underlined text}');
  });

  it('Case 8: renders hyperlinks as \\href{url}{text}', () => {
    const doc = createTestDoc([
      {
        id: 'p-link',
        type: 'paragraph',
        content: [
          {
            text: 'Visit Overleaf',
            marks: [{ type: 'link', href: 'https://www.overleaf.com' }],
          },
        ],
      },
    ]);
    const result = LatexGenerator.generate(doc, { includePreamble: false });
    expect(result.latexSource).toBe('\\href{https://www.overleaf.com}{Visit Overleaf}');
  });

  it('Case 9: renders bullet lists with \\begin{itemize} and \\item', () => {
    const doc = createTestDoc([
      {
        id: 'bl-1',
        type: 'bulletList',
        items: [
          { id: 'i1', content: [{ text: 'First item' }] },
          { id: 'i2', content: [{ text: 'Second item' }] },
        ],
      },
    ]);
    const result = LatexGenerator.generate(doc, { includePreamble: false });
    const expected = ['\\begin{itemize}', '    \\item First item', '    \\item Second item', '\\end{itemize}'].join('\n');
    expect(result.latexSource).toBe(expected);
  });

  it('Case 10: renders ordered lists with \\begin{enumerate} and \\item', () => {
    const doc = createTestDoc([
      {
        id: 'ol-1',
        type: 'orderedList',
        items: [
          { id: 'oi1', content: [{ text: 'Step one' }] },
          { id: 'oi2', content: [{ text: 'Step two' }] },
        ],
      },
    ]);
    const result = LatexGenerator.generate(doc, { includePreamble: false });
    const expected = ['\\begin{enumerate}', '    \\item Step one', '    \\item Step two', '\\end{enumerate}'].join('\n');
    expect(result.latexSource).toBe(expected);
  });

  it('Case 11: renders blockquotes with \\begin{quote}', () => {
    const doc = createTestDoc([
      {
        id: 'q-1',
        type: 'quote',
        content: [{ text: 'Simplicity is prerequisite for reliability.' }],
      },
    ]);
    const result = LatexGenerator.generate(doc, { includePreamble: false });
    const expected = ['\\begin{quote}', '    Simplicity is prerequisite for reliability.', '\\end{quote}'].join('\n');
    expect(result.latexSource).toBe(expected);
  });

  it('Case 12: renders mixed formatting (bold + italic) inside a paragraph deterministically', () => {
    const doc = createTestDoc([
      {
        id: 'p-mix',
        type: 'paragraph',
        content: [
          {
            text: 'Emphasized Strong',
            marks: [{ type: 'bold' }, { type: 'italic' }],
          },
        ],
      },
    ]);
    const result = LatexGenerator.generate(doc, { includePreamble: false });
    expect(result.latexSource).toBe('\\textbf{\\textit{Emphasized Strong}}');
  });

  it('Case 13: escapes special characters inside document paragraphs', () => {
    const doc = createTestDoc([
      {
        id: 'p-escape',
        type: 'paragraph',
        content: [
          {
            text: 'Save 20% on $50 items at A & B with #1 rated C:\\MyDocs\\file.tex, variable x_2^{y}.',
          },
        ],
      },
    ]);
    const result = LatexGenerator.generate(doc, { includePreamble: false });
    expect(result.latexSource).toBe(
      'Save 20\\% on \\$50 items at A \\& B with \\#1 rated C:\\textbackslash{}MyDocs\\textbackslash{}file.tex, variable x\\_2\\textasciicircum{}\\{y\\}.'
    );
  });

  it('Case 14: handles empty paragraphs cleanly without crashing or producing broken output', () => {
    const doc = createTestDoc([
      { id: 'p-empty-1', type: 'paragraph', content: [] },
      { id: 'p-empty-2', type: 'paragraph', content: [{ text: '' }] },
      { id: 'p-content', type: 'paragraph', content: [{ text: 'Valid paragraph' }] },
    ]);
    const result = LatexGenerator.generate(doc, { includePreamble: false });
    expect(result.latexSource).toBe('Valid paragraph');
    expect(result.warnings).toHaveLength(0);
  });

  it('renders multiple blocks in sequence separated by double newlines', () => {
    const doc = createTestDoc([
      { id: 'h1', type: 'heading', level: 1, content: [{ text: 'Header' }] },
      { id: 'p1', type: 'paragraph', content: [{ text: 'Body paragraph' }] },
      { id: 'd1', type: 'divider' },
    ]);
    const result = LatexGenerator.generate(doc, { includePreamble: false });
    expect(result.latexSource).toBe('\\section{Header}\n\nBody paragraph\n\n\\hrule');
  });

  it('renders nested lists with indentation properly', () => {
    const doc = createTestDoc([
      {
        id: 'nested-bl',
        type: 'bulletList',
        items: [
          {
            id: 'n1',
            content: [{ text: 'Parent Item' }],
            nestedList: {
              id: 'nested-child',
              type: 'bulletList',
              items: [
                { id: 'c1', content: [{ text: 'Child Item 1' }] },
                { id: 'c2', content: [{ text: 'Child Item 2' }] },
              ],
            },
          },
        ],
      },
    ]);
    const result = LatexGenerator.generate(doc, { includePreamble: false });
    const expected = [
      '\\begin{itemize}',
      '    \\item Parent Item',
      '    \\begin{itemize}',
      '        \\item Child Item 1',
      '        \\item Child Item 2',
      '    \\end{itemize}',
      '\\end{itemize}',
    ].join('\n');
    expect(result.latexSource).toBe(expected);
  });

  it('generates full document with preamble when includePreamble is true', () => {
    const doc = createTestDoc([
      { id: 'p1', type: 'paragraph', content: [{ text: 'Hello World' }] },
    ]);
    const result = LatexGenerator.generate(doc, { includePreamble: true });
    expect(result.latexSource).toContain('\\documentclass[11pt]{article}');
    expect(result.latexSource).toContain('\\usepackage[utf8]{inputenc}');
    expect(result.latexSource).toContain('\\usepackage[T1]{fontenc}');
    expect(result.latexSource).toContain('\\usepackage{hyperref}');
    expect(result.latexSource).toContain('\\usepackage{enumitem}');
    expect(result.latexSource).toContain('\\usepackage{geometry}');
    expect(result.latexSource).toContain('\\geometry{margin=1in}');
    expect(result.latexSource).toContain('\\begin{document}');
    expect(result.latexSource).toContain('Hello World');
    expect(result.latexSource).toContain('\\end{document}');
  });
});

describe('TiptapDocumentMapper - AST Bidirectional Mapping', () => {
  it('correctly maps a Tiptap document to Canonical AST', () => {
    const tiptapJson = {
      type: 'doc',
      content: [
        {
          type: 'heading',
          attrs: { level: 2 },
          content: [{ type: 'text', text: 'Education' }],
        },
        {
          type: 'paragraph',
          content: [
            {
              type: 'text',
              text: 'Amity University',
              marks: [{ type: 'bold' }],
            },
          ],
        },
      ],
    };

    const doc = TiptapDocumentMapper.toDocumentModel(tiptapJson, 'Test Title');
    expect(doc.blocks).toHaveLength(2);
    expect(doc.blocks[0].type).toBe('heading');
    expect((doc.blocks[0] as any).level).toBe(2);
    expect(doc.blocks[1].type).toBe('paragraph');
    expect((doc.blocks[1] as any).content[0].marks[0].type).toBe('bold');

    // Roundtrip back to Tiptap
    const backToTiptap = TiptapDocumentMapper.toTiptapJson(doc);
    expect(backToTiptap.type).toBe('doc');
    expect(backToTiptap.content).toHaveLength(2);
    expect(backToTiptap.content[0].type).toBe('heading');
    expect(backToTiptap.content[1].type).toBe('paragraph');
  });
});

describe('LatexGenerator - Golden Snapshot Fixtures', () => {
  const fixtures = ['resume-basic', 'academic-basic', 'lists-basic', 'formatting-basic'];
  const fixturesDir = path.resolve(__dirname, 'fixtures');

  for (const fixtureName of fixtures) {
    it(`correctly matches golden LaTeX output for fixture: ${fixtureName}`, () => {
      const jsonPath = path.join(fixturesDir, `${fixtureName}.json`);
      const texPath = path.join(fixturesDir, `${fixtureName}.tex`);

      expect(fs.existsSync(jsonPath)).toBe(true);

      const jsonRaw = fs.readFileSync(jsonPath, 'utf-8');
      const doc = JSON.parse(jsonRaw);
      const result = LatexGenerator.generate(doc);

      // If golden file does not exist yet, write it out
      if (!fs.existsSync(texPath)) {
        fs.writeFileSync(texPath, result.latexSource, 'utf-8');
      }

      const expectedTex = fs.readFileSync(texPath, 'utf-8');
      expect(result.latexSource.trim()).toBe(expectedTex.trim());
      expect(result.warnings).toHaveLength(0);
    });
  }
});
