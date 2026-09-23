# Canonical Document Model Specification

The Canonical Document Model is the central representation of all content in Reverse Overleaf. It avoids HTML semantic ambiguity and TeX macro quirks by defining structured, type-safe JSON blocks.

## JSON Schema Structure

```typescript
export interface CanonicalDocument {
  id: string;
  title: string;
  templateId?: string;
  version: number;
  metadata: DocumentMetadata;
  settings: DocumentSettings;
  blocks: DocumentBlock[];
  assets: DocumentAsset[];
}

export interface DocumentMetadata {
  author?: string;
  createdAt: string;
  updatedAt: string;
  description?: string;
  tags?: string[];
  favorite?: boolean;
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

export type DocumentBlock =
  | HeadingBlock
  | ParagraphBlock
  | ListBlock
  | QuoteBlock
  | DividerBlock
  | EquationBlock
  | TableBlock
  | CodeBlock;

export interface HeadingBlock {
  id: string;
  type: 'heading';
  level: 1 | 2 | 3 | 4 | 5 | 6;
  content: InlineSpan[];
}

export interface ParagraphBlock {
  id: string;
  type: 'paragraph';
  align?: 'left' | 'center' | 'right' | 'justify';
  content: InlineSpan[];
}

export interface ListBlock {
  id: string;
  type: 'list';
  ordered: boolean;
  items: ListItem[];
}

export interface ListItem {
  id: string;
  content: InlineSpan[];
}

export interface QuoteBlock {
  id: string;
  type: 'quote';
  content: InlineSpan[];
}

export interface DividerBlock {
  id: string;
  type: 'divider';
}

export interface InlineSpan {
  text: string;
  marks?: TextMark[];
}

export interface TextMark {
  type: 'bold' | 'italic' | 'underline' | 'code' | 'link';
  attrs?: Record<string, string>;
}
```

## Mapping to LaTeX Constructs

| Canonical AST Element | Generated LaTeX Output |
| :--- | :--- |
| `HeadingBlock(level=1)` | `\section{...}` |
| `HeadingBlock(level=2)` | `\subsection{...}` |
| `HeadingBlock(level=3)` | `\subsubsection{...}` |
| `ParagraphBlock` | `...\par\vspace{1ex}` |
| `ListBlock(ordered=false)` | `\begin{itemize}\item ... \end{itemize}` |
| `ListBlock(ordered=true)` | `\begin{enumerate}\item ... \end{enumerate}` |
| `QuoteBlock` | `\begin{quote} ... \end{quote}` |
| `DividerBlock` | `\noindent\rule{\textwidth}{0.4pt}` |
| `InlineSpan(bold)` | `\textbf{...}` |
| `InlineSpan(italic)` | `\textit{...}` |
| `InlineSpan(underline)` | `\underline{...}` |
