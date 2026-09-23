// ============================================================
// Reverse Overleaf - Canonical Document Model (Part 2)
// Strongly Typed AST as the Single Source of Truth
// ============================================================

// --- Inline Marks ---
export interface BoldMark {
  type: 'bold';
}

export interface ItalicMark {
  type: 'italic';
}

export interface UnderlineMark {
  type: 'underline';
}

export interface LinkMark {
  type: 'link';
  href: string;
  title?: string;
}

export type InlineMark = BoldMark | ItalicMark | UnderlineMark | LinkMark;

// --- Inline Nodes ---
export interface TextNode {
  text: string;
  marks?: InlineMark[];
}

// Backward compatibility alias for Part 1
export type InlineSpan = TextNode;
export type TextMark = {
  type: 'bold' | 'italic' | 'underline' | 'code' | 'link';
  attrs?: Record<string, string>;
};

// --- Block Definitions ---
export interface ParagraphBlock {
  id: string;
  type: 'paragraph';
  align?: 'left' | 'center' | 'right' | 'justify';
  content: TextNode[];
}

export interface HeadingBlock {
  id: string;
  type: 'heading';
  level: 1 | 2 | 3;
  content: TextNode[];
}

export interface ListItemNode {
  id: string;
  content: TextNode[];
  nestedList?: BulletListBlock | OrderedListBlock;
}

export interface BulletListBlock {
  id: string;
  type: 'bulletList';
  items: ListItemNode[];
}

export interface OrderedListBlock {
  id: string;
  type: 'orderedList';
  start?: number;
  items: ListItemNode[];
}

export interface QuoteBlock {
  id: string;
  type: 'quote';
  content: TextNode[];
}

export interface DividerBlock {
  id: string;
  type: 'divider';
}

export interface ImageBlock {
  id: string;
  type: 'image';
  assetId?: string;
  url?: string;
  altText?: string;
  width?: number;
  height?: number;
  caption?: string;
}

export interface PageBreakBlock {
  id: string;
  type: 'pageBreak';
}

// Discriminated union of all supported blocks
export type Block =
  | ParagraphBlock
  | HeadingBlock
  | BulletListBlock
  | OrderedListBlock
  | QuoteBlock
  | DividerBlock
  | ImageBlock
  | PageBreakBlock;

// Backward compatibility alias
export type DocumentBlock = Block | any;
export type ListItem = ListItemNode;
export type ListBlock = BulletListBlock | OrderedListBlock;

// --- Document Metadata & Settings ---
export interface DocumentMetadata {
  author?: string;
  createdAt: string;
  updatedAt: string;
  description?: string;
  tags?: string[];
  favorite?: boolean;
  status?: 'draft' | 'compiled' | 'syncing';
  pageCount?: number;
}

export interface DocumentSettings {
  documentClass: 'article' | 'report' | 'book' | 'letter' | 'resume';
  fontSize: '10pt' | '11pt' | '12pt';
  paperSize: 'a4paper' | 'letterpaper';
  margins: {
    top: string;
    bottom: string;
    left: string;
    right: string;
  };
  lineSpacing: number;
  fontFamily: string;
}

export interface DocumentAsset {
  id: string;
  fileName: string;
  url: string;
  fileSizeBytes: number;
  mimeType: string;
}

// --- Root Document Model ---
export interface DocumentModel {
  id: string;
  title: string;
  templateId?: string;
  version: number;
  metadata: DocumentMetadata;
  settings: DocumentSettings;
  blocks: Block[];
  assets?: DocumentAsset[];
}

// Backward compatibility alias
export type CanonicalDocument = DocumentModel;

// --- Conversion & API Results ---
export interface ConversionResult {
  latexSource: string;
  warnings: string[];
}

export interface ConversionJob {
  conversionId: string;
  status: 'QUEUED' | 'PROCESSING' | 'COMPLETED' | 'FAILED' | 'CANCELLED';
  progress?: number;
  stage?: string;
  documentId?: string;
  confidence?: number;
  warnings?: string[];
  errorCode?: string;
  message?: string;
}

export interface ConversionReport {
  status: string;
  confidence: number;
  pagesProcessed: number;
  warnings: string[];
}

export interface GenerateLatexResponse {
  documentId?: string;
  latexSource: string;
  generatedAt: string;
  warnings?: string[];
  version?: number;
}

export interface DocumentSummary {
  id: string;
  title: string;
  templateId?: string;
  type: string;
  updatedAt: string;
  createdAt: string;
  status: 'draft' | 'compiled' | 'syncing';
  favorite: boolean;
  thumbnailUrl?: string;
}

export interface CompileResult {
  jobId: string;
  status: 'SUCCESS' | 'ERROR' | 'QUEUED';
  pdfUrl?: string | null;
  compilationTimeMs?: number;
  compilerLog?: string;
}
