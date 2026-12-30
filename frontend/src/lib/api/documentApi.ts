import type {
  DocumentModel,
  DocumentSummary,
  GenerateLatexResponse,
  CompileResult,
} from '@/types/document';
import { createDocumentFromTemplate } from '@/constants/templates';
import { LatexGenerator } from '@/features/latex/LatexGenerator';
import { validateDocumentModel } from '@/lib/validation/documentValidation';
import { authFetch } from '@/lib/api/authFetch';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api';
const USE_MOCK_API = import.meta.env.VITE_USE_MOCK_API === 'true';

let mockDocuments: DocumentSummary[] = [
  {
    id: 'doc-resume-01',
    title: 'Senior Software Engineer Resume',
    type: 'Resume',
    templateId: 'resume',
    status: 'compiled',
    updatedAt: '12 mins ago',
    createdAt: '2026-09-20',
    favorite: true,
  },
];

async function extractErrorMessage(response: Response, fallback: string): Promise<string> {
  const errData = await response.json().catch(() => ({}));
  return errData.message || errData.error || fallback;
}

export const documentApi = {
  async getDocuments(): Promise<DocumentSummary[]> {
    if (USE_MOCK_API) return [...mockDocuments];
    const response = await authFetch(`${API_BASE_URL}/documents`, {
      headers: { 'Content-Type': 'application/json' },
    });
    if (!response.ok) {
      throw new Error(await extractErrorMessage(response, 'Failed to load documents'));
    }
    const data = await response.json();
    return data.data || data;
  },

  async getDocument(id: string): Promise<DocumentModel> {
    if (USE_MOCK_API) {
      const match = mockDocuments.find((d) => d.id === id);
      return createDocumentFromTemplate(match?.templateId || 'resume', match?.title || 'Loaded Document');
    }
    const response = await authFetch(`${API_BASE_URL}/documents/${encodeURIComponent(id)}`);
    if (!response.ok) {
      throw new Error(await extractErrorMessage(response, 'Document not found'));
    }
    const data = await response.json();
    return data.data || data;
  },

  async createDocument(templateId: string = 'blank', customTitle?: string): Promise<DocumentModel> {
    if (USE_MOCK_API) {
      const newDoc = createDocumentFromTemplate(templateId, customTitle);
      mockDocuments.unshift({
        id: newDoc.id,
        title: newDoc.title,
        type: templateId.charAt(0).toUpperCase() + templateId.slice(1),
        templateId,
        status: 'draft',
        updatedAt: 'Just now',
        createdAt: new Date().toISOString(),
        favorite: false,
      });
      return newDoc;
    }
    const response = await authFetch(`${API_BASE_URL}/documents`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ templateId, title: customTitle }),
    });
    if (!response.ok) {
      throw new Error(await extractErrorMessage(response, 'Create document failed'));
    }
    const data = await response.json();
    return data.data || data;
  },

  async updateDocument(id: string, doc: DocumentModel): Promise<DocumentModel> {
    if (USE_MOCK_API) return doc;
    const response = await authFetch(`${API_BASE_URL}/documents/${encodeURIComponent(id)}`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(doc),
    });
    if (!response.ok) {
      throw new Error(await extractErrorMessage(response, 'Update document failed'));
    }
    const data = await response.json();
    return data.data || data;
  },

  async deleteDocument(id: string): Promise<void> {
    if (USE_MOCK_API) {
      mockDocuments = mockDocuments.filter((d) => d.id !== id);
      return;
    }
    const response = await authFetch(`${API_BASE_URL}/documents/${encodeURIComponent(id)}`, {
      method: 'DELETE',
    });
    if (!response.ok) {
      throw new Error(await extractErrorMessage(response, 'Delete document failed'));
    }
  },

  async generateLatex(doc: DocumentModel): Promise<GenerateLatexResponse> {
    if (USE_MOCK_API) {
      const result = LatexGenerator.generate(doc);
      return {
        documentId: doc.id,
        latexSource: result.latexSource,
        generatedAt: new Date().toISOString(),
        warnings: result.warnings,
        version: doc.version,
      };
    }
    const response = await authFetch(`${API_BASE_URL}/documents/generate-latex`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ document: doc }),
    });
    if (!response.ok) {
      throw new Error(await extractErrorMessage(response, 'LaTeX generation failed'));
    }
    return await response.json();
  },

  async validateDocument(doc: DocumentModel): Promise<{ valid: boolean; errors: string[] }> {
    if (USE_MOCK_API) return validateDocumentModel(doc);
    const response = await authFetch(`${API_BASE_URL}/documents/validate`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ document: doc }),
    });
    if (!response.ok) {
      throw new Error(await extractErrorMessage(response, 'Validation request failed'));
    }
    return await response.json();
  },

  async compileLatex(documentId: string, latexSource: string): Promise<CompileResult> {
    const response = await authFetch(`${API_BASE_URL}/documents/${encodeURIComponent(documentId)}/compile`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ source: latexSource }),
    });
    if (!response.ok) {
      throw new Error(await extractErrorMessage(response, 'Compilation failed'));
    }
    return await response.json();
  },

  async uploadPdf(file: File): Promise<{ uploadId: string; fileName: string; size: number; status: string }> {
    const formData = new FormData();
    formData.append('file', file);

    const response = await authFetch(`${API_BASE_URL}/uploads/pdf`, {
      method: 'POST',
      body: formData,
    });
    if (!response.ok) {
      throw new Error(await extractErrorMessage(response, 'Upload failed'));
    }
    return await response.json();
  },

  async createConversionJob(uploadId: string): Promise<{ conversionId: string; status: string }> {
    const response = await authFetch(`${API_BASE_URL}/conversions/pdf/${encodeURIComponent(uploadId)}`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
    });
    if (!response.ok) {
      throw new Error(await extractErrorMessage(response, 'Failed to create conversion job'));
    }
    return await response.json();
  },

  async getConversionStatus(conversionId: string): Promise<any> {
    const response = await authFetch(`${API_BASE_URL}/conversions/${encodeURIComponent(conversionId)}`);
    if (!response.ok) {
      throw new Error(await extractErrorMessage(response, 'Conversion job not found'));
    }
    return await response.json();
  },

  getUploadedPdfUrl(uploadId: string): string {
    return `${API_BASE_URL}/uploads/${encodeURIComponent(uploadId)}/file`;
  },
};
