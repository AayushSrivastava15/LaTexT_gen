import type { DocumentModel, Block } from '@/types/document';

export interface TemplateDefinition {
  id: string;
  name: string;
  description: string;
  category: 'General' | 'Career' | 'Academic' | 'Technical';
  documentClass: 'article' | 'report' | 'book' | 'letter' | 'resume';
  thumbnailColor: string;
  blocks: Block[];
}

function genId(prefix: string = 'b'): string {
  return `${prefix}_${Math.random().toString(36).substring(2, 9)}`;
}

export const TEMPLATES: TemplateDefinition[] = [
  {
    id: 'blank',
    name: 'Blank Document',
    description: 'Start with a clean sheet and full formatting freedom.',
    category: 'General',
    documentClass: 'article',
    thumbnailColor: 'bg-slate-100 text-slate-700',
    blocks: [
      {
        id: genId(),
        type: 'heading',
        level: 1,
        content: [{ text: 'Untitled Document' }],
      },
      {
        id: genId(),
        type: 'paragraph',
        content: [{ text: 'Start writing your document here...' }],
      },
    ],
  },
  {
    id: 'resume',
    name: 'Professional Resume',
    description: 'Clean, ATS-friendly modern resume layout with structured sections.',
    category: 'Career',
    documentClass: 'resume',
    thumbnailColor: 'bg-indigo-50 text-indigo-700',
    blocks: [
      {
        id: genId(),
        type: 'heading',
        level: 1,
        content: [{ text: 'Alex Mercer' }],
      },
      {
        id: genId(),
        type: 'paragraph',
        align: 'center',
        content: [
          { text: 'San Francisco, CA | alex.mercer@email.com | github.com/alexmercer | linkedin.com/in/alexmercer' },
        ],
      },
      {
        id: genId(),
        type: 'divider',
      },
      {
        id: genId(),
        type: 'heading',
        level: 2,
        content: [{ text: 'Professional Experience' }],
      },
      {
        id: genId(),
        type: 'paragraph',
        content: [
          { text: 'Senior Software Engineer', marks: [{ type: 'bold' }] },
          { text: ' -- Apex Cloud Systems (2022 - Present)' },
        ],
      },
      {
        id: genId(),
        type: 'bulletList',
        items: [
          {
            id: genId('li'),
            content: [{ text: 'Architected distributed event streaming pipeline handling 40M+ events per day with 99.99% reliability.' }],
          },
          {
            id: genId('li'),
            content: [{ text: 'Reduced cloud infrastructure cost by 35% through container workload consolidation and serverless optimization.' }],
          },
          {
            id: genId('li'),
            content: [{ text: 'Mentored 6 junior and mid-level engineers in distributed system design patterns and test-driven development.' }],
          },
        ],
      },
      {
        id: genId(),
        type: 'heading',
        level: 2,
        content: [{ text: 'Education' }],
      },
      {
        id: genId(),
        type: 'paragraph',
        content: [
          { text: 'B.S. in Computer Science', marks: [{ type: 'bold' }] },
          { text: ' -- University of California, Berkeley (2018 - 2022)' },
        ],
      },
      {
        id: genId(),
        type: 'heading',
        level: 2,
        content: [{ text: 'Technical Skills' }],
      },
      {
        id: genId(),
        type: 'bulletList',
        items: [
          {
            id: genId('li'),
            content: [
              { text: 'Languages: ', marks: [{ type: 'bold' }] },
              { text: 'TypeScript, Go, Java, Python, SQL, C++' },
            ],
          },
          {
            id: genId('li'),
            content: [
              { text: 'Technologies: ', marks: [{ type: 'bold' }] },
              { text: 'React, Spring Boot, Docker, Kubernetes, PostgreSQL, Kafka, AWS' },
            ],
          },
        ],
      },
    ],
  },
  {
    id: 'academic-cv',
    name: 'Academic CV',
    description: 'Comprehensive curriculum vitae for researchers, scholars, and professors.',
    category: 'Academic',
    documentClass: 'article',
    thumbnailColor: 'bg-emerald-50 text-emerald-700',
    blocks: [
      {
        id: genId(),
        type: 'heading',
        level: 1,
        content: [{ text: 'Dr. Evelyn Vance' }],
      },
      {
        id: genId(),
        type: 'paragraph',
        content: [{ text: 'Department of Computer Science & Artificial Intelligence, Stanford University' }],
      },
      {
        id: genId(),
        type: 'divider',
      },
      {
        id: genId(),
        type: 'heading',
        level: 2,
        content: [{ text: 'Research Interests' }],
      },
      {
        id: genId(),
        type: 'paragraph',
        content: [{ text: 'Formal verification of neural networks, neurosymbolic reasoning, and compiler optimization for heterogeneous accelerators.' }],
      },
      {
        id: genId(),
        type: 'heading',
        level: 2,
        content: [{ text: 'Selected Publications' }],
      },
      {
        id: genId(),
        type: 'orderedList',
        items: [
          {
            id: genId('li'),
            content: [{ text: 'Vance, E., et al. "Bounded Model Checking for Transformer Attention Layers." In Proc. NeurIPS 2025.' }],
          },
          {
            id: genId('li'),
            content: [{ text: 'Vance, E. & Lin, K. "Certified Safety Invariants in Autonomous Decision Systems." In Proc. PLDI 2024.' }],
          },
        ],
      },
    ],
  },
  {
    id: 'research-paper',
    name: 'Research Paper',
    description: 'Standard IEEE/ACM style conference and journal paper structure.',
    category: 'Academic',
    documentClass: 'article',
    thumbnailColor: 'bg-violet-50 text-violet-700',
    blocks: [
      {
        id: genId(),
        type: 'heading',
        level: 1,
        content: [{ text: 'High-Throughput Canonical AST Transformations in Browser Runtimes' }],
      },
      {
        id: genId(),
        type: 'paragraph',
        align: 'center',
        content: [{ text: 'A. Author, B. Collaborator, C. Advisor', marks: [{ type: 'italic' }] }],
      },
      {
        id: genId(),
        type: 'heading',
        level: 2,
        content: [{ text: 'Abstract' }],
      },
      {
        id: genId(),
        type: 'quote',
        content: [{ text: 'This paper presents a formal evaluation of bidirectional AST serialization between ProseMirror data models and TeX syntactical trees. We demonstrate sub-millisecond synchronization guarantees for documents up to 50,000 tokens.' }],
      },
      {
        id: genId(),
        type: 'heading',
        level: 2,
        content: [{ text: '1. Introduction' }],
      },
      {
        id: genId(),
        type: 'paragraph',
        content: [{ text: 'Typesetting systems have historically enforced a dichotomy between visual manipulation and deterministic code-based formatting. By establishing an intermediate canonical AST layer, modern web applications can reconcile this divide without semantic loss.' }],
      },
    ],
  },
  {
    id: 'report',
    name: 'Technical Report',
    description: 'Detailed formal engineering design report with chapters and sections.',
    category: 'Technical',
    documentClass: 'report',
    thumbnailColor: 'bg-amber-50 text-amber-700',
    blocks: [
      {
        id: genId(),
        type: 'heading',
        level: 1,
        content: [{ text: 'Quarterly Cloud Architecture & Security Audit' }],
      },
      {
        id: genId(),
        type: 'paragraph',
        content: [{ text: 'Prepared for the Enterprise Architecture Board by Infrastructure Security Group.' }],
      },
      {
        id: genId(),
        type: 'divider',
      },
      {
        id: genId(),
        type: 'heading',
        level: 2,
        content: [{ text: 'Executive Summary' }],
      },
      {
        id: genId(),
        type: 'paragraph',
        content: [{ text: 'During Q3 2026, the global infrastructure completed zero-trust network segregation across all production VPC peering connections. Vulnerability remediation metrics improved by 42% compared to the previous quarter.' }],
      },
    ],
  },
];

export function createDocumentFromTemplate(templateId: string, customTitle?: string): DocumentModel {
  const template = TEMPLATES.find((t) => t.id === templateId) || TEMPLATES[0];
  const now = new Date().toISOString();

  return {
    id: 'doc_' + Math.random().toString(36).substring(2, 9),
    title: customTitle || template.name,
    templateId: template.id,
    version: 1,
    metadata: {
      author: 'Current User',
      createdAt: now,
      updatedAt: now,
      description: template.description,
      status: 'draft',
      favorite: false,
    },
    settings: {
      documentClass: template.documentClass,
      fontSize: '11pt',
      paperSize: 'a4paper',
      margins: {
        top: '1in',
        bottom: '1in',
        left: '1in',
        right: '1in',
      },
      lineSpacing: 1.5,
      fontFamily: 'Inter',
    },
    blocks: JSON.parse(JSON.stringify(template.blocks)),
    assets: [],
  };
}
