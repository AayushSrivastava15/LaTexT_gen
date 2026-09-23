import { TiptapDocumentMapper } from './tiptap-document-mapper';
import type { Block, DocumentModel } from '@/types/document';

export function generateBlockId(prefix: string = 'b'): string {
  return `${prefix}_${Math.random().toString(36).substring(2, 9)}`;
}

export function tiptapJsonToCanonicalBlocks(tiptapJson: any): Block[] {
  return TiptapDocumentMapper.map(tiptapJson).blocks;
}

export function canonicalBlocksToTiptapJson(blocks: Block[]): any {
  const dummyDoc: DocumentModel = {
    id: 'temp',
    title: 'temp',
    version: 1,
    metadata: { createdAt: '', updatedAt: '' },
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
  return TiptapDocumentMapper.toTiptapJson(dummyDoc);
}
