import { describe, it, expect } from 'vitest';
import { LatexGenerator } from '../features/latex/LatexGenerator';
import { ResumeTemplateGenerator } from '../features/latex/templates/ResumeTemplateGenerator';
import { createDocumentFromTemplate } from '../constants/templates';
import type { DocumentModel } from '../types/document';

describe('ResumeTemplateGenerator - ATS Resume LaTeX Production', () => {
  it('generates an authentic ATS-friendly resume LaTeX template from template document', () => {
    const doc: DocumentModel = createDocumentFromTemplate('resume', 'Jane Doe - Senior Full Stack Engineer');

    const result = LatexGenerator.generate(doc);

    // Verify preamble specifications
    expect(result.latexSource).toContain('\\documentclass[11pt,a4paper]{article}');
    expect(result.latexSource).toContain('\\usepackage{titlesec}');
    expect(result.latexSource).toContain('\\usepackage{enumitem}');
    expect(result.latexSource).toContain('\\usepackage{hyperref}');
    expect(result.latexSource).toContain('\\geometry{margin=0.75in}');
    expect(result.latexSource).toContain('\\titlerule');

    // Verify Candidate Header (Centered, bold, large)
    expect(result.latexSource).toContain('Alex Mercer');
    expect(result.latexSource).toContain('\\LARGE\\bfseries');

    // Verify Contact Info row
    expect(result.latexSource).toMatch(/github\.com|linkedin\.com|@/);

    // Verify Section Headings with dividing titlerule format
    expect(result.latexSource).toContain('\\section*{Professional Experience}');
    expect(result.latexSource).toContain('\\section*{Education}');
    expect(result.latexSource).toContain('\\section*{Technical Skills}');

    // Verify Itemize List with tight spacing
    expect(result.latexSource).toContain('\\begin{itemize}');
    expect(result.latexSource).toContain('\\item');
    expect(result.latexSource).toContain('\\end{itemize}');

    // CRITICAL: Ensure ABSOLUTELY NO mock/system text in generated LaTeX
    expect(result.latexSource).not.toContain('Compiled Document');
    expect(result.latexSource).not.toContain('XeLaTeX Output Preview');
    expect(result.latexSource).not.toContain('Document Version:');
    expect(result.latexSource).not.toContain('Mock compiler');
  });

  it('formats custom resume documents with ResumeTemplateGenerator directly', () => {
    const doc: DocumentModel = {
      id: 'custom-resume',
      title: 'Alex Smith Resume',
      version: 1,
      templateId: 'resume',
      metadata: { createdAt: '', updatedAt: '' },
      settings: {
        documentClass: 'resume',
        fontSize: '10pt',
        paperSize: 'letterpaper',
        margins: { top: '0.6in', bottom: '0.6in', left: '0.75in', right: '0.75in' },
        lineSpacing: 1.0,
        fontFamily: 'Inter',
      },
      blocks: [
        {
          id: 'b1',
          type: 'heading',
          level: 1,
          content: [{ text: 'Alex Smith' }],
        },
        {
          id: 'b2',
          type: 'paragraph',
          content: [{ text: 'alex@example.com | (555) 123-4567 | San Francisco, CA' }],
        },
        {
          id: 'b3',
          type: 'heading',
          level: 2,
          content: [{ text: 'Work Experience' }],
        },
        {
          id: 'b4',
          type: 'paragraph',
          content: [
            { text: 'Staff Software Engineer', marks: [{ type: 'bold' }] },
            { text: ' -- Acme Corp (2021 - Present)' },
          ],
        },
        {
          id: 'b5',
          type: 'bulletList',
          items: [
            { id: 'i1', content: [{ text: 'Architected distributed event-driven systems handling 50k ops/sec.' }] },
            { id: 'i2', content: [{ text: 'Cut latency by 45% using optimized in-memory cache.' }] },
          ],
        },
      ],
    };

    const result = ResumeTemplateGenerator.generate(doc);

    expect(result.latexSource).toContain('Alex Smith');
    expect(result.latexSource).toContain('alex@example.com');
    expect(result.latexSource).toContain('\\section*{Work Experience}');
    expect(result.latexSource).toContain('\\textbf{Staff Software Engineer}');
    expect(result.latexSource).toContain('Architected distributed event-driven systems');
    expect(result.latexSource).toContain('\\end{document}');
  });
});
