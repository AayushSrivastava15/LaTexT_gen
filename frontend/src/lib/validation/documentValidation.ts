import { z } from 'zod';
import type { 
  DocumentModel, 
  Block, 
  ParagraphBlock, 
  HeadingBlock, 
  BulletListBlock, 
  OrderedListBlock, 
  QuoteBlock, 
  DividerBlock,
  ListItemNode,
  TextNode,
  InlineMark 
} from '@/types/document';

// --- Marks Validation ---
export const BoldMarkSchema = z.object({
  type: z.literal('bold'),
});

export const ItalicMarkSchema = z.object({
  type: z.literal('italic'),
});

export const UnderlineMarkSchema = z.object({
  type: z.literal('underline'),
});

export const LinkMarkSchema = z.object({
  type: z.literal('link'),
  href: z.string().min(1, 'Link URL cannot be empty'),
  title: z.string().optional(),
});

export const InlineMarkSchema = z.discriminatedUnion('type', [
  BoldMarkSchema,
  ItalicMarkSchema,
  UnderlineMarkSchema,
  LinkMarkSchema,
]);

// --- Text Node Validation ---
export const TextNodeSchema = z.object({
  text: z.string(),
  marks: z.array(InlineMarkSchema).optional(),
});

// --- Block Validations ---
export const ParagraphBlockSchema = z.object({
  id: z.string(),
  type: z.literal('paragraph'),
  align: z.enum(['left', 'center', 'right', 'justify']).optional(),
  content: z.array(TextNodeSchema),
});

export const HeadingBlockSchema = z.object({
  id: z.string(),
  type: z.literal('heading'),
  level: z.union([z.literal(1), z.literal(2), z.literal(3)]),
  content: z.array(TextNodeSchema),
});

export const ListItemNodeSchema: z.ZodType<ListItemNode> = z.lazy(() =>
  z.object({
    id: z.string(),
    content: z.array(TextNodeSchema),
    nestedList: z.union([BulletListBlockSchema, OrderedListBlockSchema]).optional(),
  })
);

export const BulletListBlockSchema: z.ZodType<BulletListBlock> = z.lazy(() =>
  z.object({
    id: z.string(),
    type: z.literal('bulletList'),
    items: z.array(ListItemNodeSchema),
  })
);

export const OrderedListBlockSchema: z.ZodType<OrderedListBlock> = z.lazy(() =>
  z.object({
    id: z.string(),
    type: z.literal('orderedList'),
    start: z.number().int().positive().optional(),
    items: z.array(ListItemNodeSchema),
  })
);

export const QuoteBlockSchema = z.object({
  id: z.string(),
  type: z.literal('quote'),
  content: z.array(TextNodeSchema),
});

export const DividerBlockSchema = z.object({
  id: z.string(),
  type: z.literal('divider'),
});

export const BlockSchema: z.ZodType<Block> = z.union([
  ParagraphBlockSchema,
  HeadingBlockSchema,
  BulletListBlockSchema,
  OrderedListBlockSchema,
  QuoteBlockSchema,
  DividerBlockSchema,
]);

export const DocumentSettingsSchema = z.object({
  documentClass: z.enum(['article', 'report', 'book', 'letter', 'resume']),
  fontSize: z.enum(['10pt', '11pt', '12pt']),
  paperSize: z.enum(['a4paper', 'letterpaper']),
  margins: z.object({
    top: z.string(),
    bottom: z.string(),
    left: z.string(),
    right: z.string(),
  }),
  lineSpacing: z.number().positive(),
  fontFamily: z.string(),
});

export const DocumentMetadataSchema = z.object({
  author: z.string().optional(),
  createdAt: z.string(),
  updatedAt: z.string(),
  description: z.string().optional(),
  tags: z.array(z.string()).optional(),
  favorite: z.boolean().optional(),
  status: z.enum(['draft', 'compiled', 'syncing']).optional(),
  pageCount: z.number().int().optional(),
});

export const DocumentModelSchema = z.object({
  id: z.string(),
  title: z.string().min(1, 'Title cannot be empty'),
  templateId: z.string().optional(),
  version: z.number().int(),
  metadata: DocumentMetadataSchema,
  settings: DocumentSettingsSchema,
  blocks: z.array(BlockSchema),
  assets: z.array(z.any()).optional(),
});

/**
 * Validates a document model data safely.
 * Returns errors without throwing an exception.
 */
export function validateDocumentModel(data: unknown): { valid: boolean; errors: string[]; data?: DocumentModel } {
  const result = DocumentModelSchema.safeParse(data);
  if (result.success) {
    return { valid: true, errors: [], data: result.data as DocumentModel };
  }
  const errors = result.error.issues.map((e: z.ZodIssue) => `${e.path.join('.')}: ${e.message}`);
  return { valid: false, errors };
}
