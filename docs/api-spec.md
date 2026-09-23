# Reverse Overleaf REST API Specification

Base URL: `http://localhost:8080/api`

## Standard Error Schema
All error responses adhere to the standard payload:
```json
{
  "timestamp": "2026-09-23T10:00:00Z",
  "status": 400,
  "error": "BAD_REQUEST",
  "message": "Field 'title' cannot be blank",
  "path": "/api/documents",
  "traceId": "c88f9189-d4ee-48f8-a154-2ea0731b819a"
}
```

## Endpoints

### 1. Health & Diagnostics
- `GET /health`
  - **Response 200**:
    ```json
    {
      "status": "UP",
      "timestamp": "2026-09-23T10:00:00Z",
      "version": "1.0.0-SNAPSHOT",
      "services": {
        "storage": "READY",
        "compiler": "STUB_ACTIVE"
      }
    }
    ```

### 2. Document Management
- `GET /documents`
  - Query Params: `search`, `templateId`, `favorite`, `page`, `size`
  - **Response 200**: List of document summaries.

- `POST /documents`
  - **Body**: `DocumentCreateRequest` (`title`, `templateId`, `documentClass`)
  - **Response 201**: Created `CanonicalDocument`.

- `GET /documents/{id}`
  - **Response 200**: Full `CanonicalDocument` structure.

- `PUT /documents/{id}`
  - **Body**: `DocumentUpdateRequest` (`title`, `blocks`, `settings`, `metadata`)
  - **Response 200**: Updated `CanonicalDocument`.

- `DELETE /documents/{id}`
  - **Response 204**: No Content.

### 3. LaTeX Generation & Compilation
- `POST /documents/{id}/generate-latex`
  - Optional Body: Overriding `settings` or `blocks`
  - **Response 200**:
    ```json
    {
      "documentId": "doc-123",
      "latexSource": "\\documentclass{article}...",
      "generatedAt": "2026-09-23T10:00:00Z",
      "warnings": []
    }
    ```

- `POST /documents/{id}/compile`
  - Optional Body: `latexSource` (allows compiling custom user edits from Monaco)
  - **Response 200**:
    ```json
    {
      "jobId": "job-89412",
      "status": "SUCCESS",
      "pdfUrl": "/api/documents/doc-123/preview.pdf",
      "compilationTimeMs": 142,
      "compilerLog": "Output written on document.pdf (1 page, 32185 bytes)."
    }
    ```

### 4. Exports
- `POST /documents/{id}/export/docx`
  - **Response 200**: Download link / base64 or binary DOCX stream.

### 5. File Uploads
- `POST /uploads/pdf`
  - Form Data: `file: MultipartFile`
  - **Response 202**:
    ```json
    {
      "uploadId": "upl-542",
      "filename": "sample_paper.pdf",
      "status": "UPLOADED",
      "message": "PDF uploaded successfully. Extraction queued for Part 2."
    }
    ```
