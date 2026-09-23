import { describe, it, expect } from 'vitest';
import { LatexGenerator } from '../features/latex/LatexGenerator';
import { TiptapDocumentMapper } from '../lib/editor/tiptap-document-mapper';
import type { DocumentModel, ImageBlock, PageBreakBlock } from '../types/document';

describe('LatexGenerator - Part 3 Extensions (Image and PageBreak)', () => {
  const baseDoc: DocumentModel = {
    id: 'doc-part3',
    title: 'Part 3 Test Document',
    version: 1,
    metadata: {
      author: 'Test Engineer',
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
    blocks: [],
  };

  it('renders an ImageBlock using \\includegraphics and includes graphicx package in preamble', () => {
    const imgBlock: ImageBlock = {
      id: 'img1',
      type: 'image',
      assetId: 'asset-123',
      url: '/api/storage/assets/chart.png',
      altText: 'Architecture Diagram',
      width: 400,
      height: 300,
    };

    const doc: DocumentModel = {
      ...baseDoc,
      blocks: [imgBlock],
    };

    const result = LatexGenerator.generate(doc, { includePreamble: true });
    expect(result.latexSource).toContain('\\usepackage{graphicx}');
    expect(result.latexSource).toContain('\\begin{center}');
    expect(result.latexSource).toContain('\\includegraphics[width=0.8\\linewidth]{/api/storage/assets/chart.png}');
    expect(result.latexSource).toContain('\\end{center}');
  });

  it('renders a PageBreakBlock using \\newpage', () => {
    const pbBlock: PageBreakBlock = {
      id: 'pb1',
      type: 'pageBreak',
    };

    const doc: DocumentModel = {
      ...baseDoc,
      blocks: [
        { id: 'p1', type: 'paragraph', content: [{ text: 'Page one text' }] },
        pbBlock,
        { id: 'p2', type: 'paragraph', content: [{ text: 'Page two text' }] },
      ],
    };

    const result = LatexGenerator.generate(doc, { includePreamble: false });
    expect(result.latexSource).toBe('Page one text\n\n\\newpage\n\nPage two text');
  });

  it('correctly maps ImageBlock and PageBreakBlock to Tiptap JSON without errors', () => {
    const doc: DocumentModel = {
      ...baseDoc,
      blocks: [
        { id: 'img1', type: 'image', altText: 'Chart' },
        { id: 'pb1', type: 'pageBreak' },
      ],
    };

    const tiptapJson = TiptapDocumentMapper.toTiptapJson(doc);
    expect(tiptapJson.type).toBe('doc');
    expect(tiptapJson.content).toHaveLength(2);
    expect(tiptapJson.content[0].type).toBe('paragraph');
    expect(tiptapJson.content[0].content[0].text).toContain('[Image: Chart]');
    expect(tiptapJson.content[1].type).toBe('horizontalRule');
  });
});
