import type { DocumentModel } from '@/types/document';

export interface IDocumentPersistenceService {
  saveDocument(doc: DocumentModel): Promise<DocumentModel>;
  loadDocument(id: string): Promise<DocumentModel | null>;
  deleteDocument(id: string): Promise<void>;
  listDocuments(): Promise<DocumentModel[]>;
}

export class InMemoryDocumentPersistenceService implements IDocumentPersistenceService {
  private static storage: Map<string, DocumentModel> = new Map();

  async saveDocument(doc: DocumentModel): Promise<DocumentModel> {
    const updated = {
      ...doc,
      version: (doc.version || 0) + 1,
      metadata: {
        ...doc.metadata,
        updatedAt: new Date().toISOString(),
      },
    };
    InMemoryDocumentPersistenceService.storage.set(doc.id, updated);
    return updated;
  }

  async loadDocument(id: string): Promise<DocumentModel | null> {
    return InMemoryDocumentPersistenceService.storage.get(id) || null;
  }

  async deleteDocument(id: string): Promise<void> {
    InMemoryDocumentPersistenceService.storage.delete(id);
  }

  async listDocuments(): Promise<DocumentModel[]> {
    return Array.from(InMemoryDocumentPersistenceService.storage.values());
  }
}

export const documentPersistenceService: IDocumentPersistenceService =
  new InMemoryDocumentPersistenceService();
