# Reverse Overleaf

A production-grade web application that inverts the traditional LaTeX workflow: write visually on an interactive document canvas, automatically generate clean LaTeX in real-time, compile to PDF, and export across multiple formats.

---

## 1. Architectural Philosophy: Canonical Document AST

Unlike fragile converters that attempt naive `HTML -> LaTeX` transformations, Reverse Overleaf establishes a **Canonical Document AST (Abstract Syntax Tree)** as its single source of truth:

```
                           WYSIWYG Editor (Tiptap)
                                      |
                                      v
                        Document AST / Canonical JSON
                                      |
                       +--------------+--------------+
                       |                             |
                       v                             v
                LaTeX Generator                DOCX Generator
                       |                             |
                       v                             v
                LaTeX Compiler                      Word
            (Sandboxed Container)
                       |
                       v
                      PDF
                       |
                       v
             Live PDF Preview Pane
```

- **Frontend**: Real-time event-driven bidirectional serialization between Tiptap ProseMirror nodes and the Canonical AST.
- **Backend**: Type-safe polymorphic Jakarta-validated domain model supporting deterministic compilation and export.

---

## 2. Technology Stack

### Frontend
- **Framework**: React 19 + TypeScript + Vite
- **Styling**: Tailwind CSS (custom Notion/Linear-inspired light-first design system)
- **Rich Document Editor**: Tiptap (`@tiptap/react`, `@tiptap/starter-kit`, `@tiptap/extension-underline`, `@tiptap/extension-text-align`, `@tiptap/extension-link`)
- **Code Editor**: Monaco Editor (`@monaco-editor/react`, dark VS Code theme, JetBrains Mono font)
- **PDF Preview**: High-fidelity PDF viewer architecture with page navigation, zoom, and fit controls
- **Icons**: Lucide React
- **Animations**: Framer Motion
- **State Management**: Zustand (editor workspace, layout, and document state) + TanStack Query (server state)
- **Routing**: React Router DOM (v7)

### Backend
- **Framework**: Spring Boot 3.3.4 (Modular Monolith)
- **Language**: Java 21 / 25
- **Build Tool**: Maven Wrapper (`mvnw`, `mvnw.cmd`)
- **Security**: Spring Security + Stateless REST + CORS + Correlation `X-Trace-Id` Filter
- **Storage**: Pluggable `FileStorageService` & `DocumentRepository` abstractions (In-Memory Development Provider + Cloud Firestore/Firebase Storage stubs)
- **Compiler Architecture**: Sandboxed container compiler interface (`LatexCompiler`)

---

## 3. Monorepo Project Structure

```
project-root/
|-- frontend/
|   |-- src/
|   |   |-- app/
|   |   |   |-- router/            # React Router v7 route definitions
|   |   |   |-- providers/         # TanStack Query & Toast providers
|   |   |   └-- store/             # Zustand editor & layout store
|   |   |-- components/
|   |   |   |-- ui/                # Button, Input, Badge, Card, Tooltip, Toast, ErrorBoundary
|   |   |   |-- editor/            # Tiptap RichTextEditor & Resizable 3-panel workspace
|   |   |   |-- layout/            # TopToolbar with status & export menu
|   |   |   |-- document/          # DocumentCard, DocumentSettingsModal
|   |   |   |-- latex/             # MonacoLatexEditor code pane
|   |   |   |-- preview/           # PdfPreview typeset viewer
|   |   |   └-- upload/            # PdfUploadModal
|   |   |-- pages/
|   |   |   |-- LandingPage.tsx    # Hero, product illustration, feature sections
|   |   |   |-- DashboardPage.tsx  # Document grid, templates, sidebar navigation
|   |   |   |-- EditorPage.tsx     # 3-panel workspace orchestrator
|   |   |   └-- NotFoundPage.tsx   # 404 page
|   |   |-- features/
|   |   |   └-- latex/             # Client-side real-time LaTeX generator
|   |   |-- lib/
|   |   |   |-- api/               # REST API client with offline mock fallback
|   |   |   |-- editor/            # Bidirectional AST serializer / deserializer
|   |   |   └-- firebase/          # Client Firebase configuration & abstractions
|   |   |-- types/                 # Canonical AST and DTO interfaces
|   |   └-- styles/                # Tailwind & Inter / JetBrains Mono styling
|   |-- package.json
|   |-- vite.config.ts
|   └-- tailwind.config.js
|
|-- backend/
|   |-- src/main/java/com/app/
|   |   |-- Application.java       # Spring Boot main entrypoint
|   |   |-- config/                # CorsConfig, FirebaseConfig
|   |   |-- security/              # SecurityConfig, TraceIdFilter
|   |   |-- controller/            # HealthController, UploadController
|   |   |-- dto/                   # ApiResponse, ErrorResponse
|   |   |-- exception/             # GlobalExceptionHandler (@ControllerAdvice)
|   |   |-- document/
|   |   |   |-- controller/        # DocumentController (CRUD, compile, generate)
|   |   |   |-- service/           # DocumentServiceImpl
|   |   |   |-- repository/        # DocumentRepository (InMemory & Firestore)
|   |   |   |-- model/             # CanonicalDocument, DocumentBlock, InlineSpan
|   |   |   └-- dto/               # DocumentCreateRequest, DocumentSummaryDto
|   |   |-- latex/
|   |   |   |-- generator/         # LatexGenerator, LatexGeneratorImpl, LatexEscaper
|   |   |   |-- compiler/          # LatexCompiler, SandboxedCompilerStub
|   |   |   └-- service/           # LatexService
|   |   |-- export/docx/           # DocxExportService
|   |   └-- storage/               # FileStorageService (InMemory & Firebase)
|   |-- pom.xml
|   └-- mvnw.cmd / mvnw
|
|-- docs/
|   |-- architecture.md
|   |-- canonical-document-model.md
|   └-- api-spec.md
|
|-- docker-compose.yml
|-- .env.example
|-- .gitignore
└-- README.md
```

---

## 4. How to Run Locally

### Prerequisites
- Node.js 18+ (tested with Node 24.19 / npm 11.17)
- Java 21+ (tested with OpenJDK 25)

### Running the Frontend
```bash
cd frontend
npm install
npm run dev
```
The frontend starts at: `http://localhost:5173`

### Running the Backend
From the `backend/` directory:
```bash
# On Windows (PowerShell or CMD)
.\mvnw.cmd spring-boot:run

# On Linux / macOS
./mvnw spring-boot:run
```
The backend starts at: `http://localhost:8080`
Health check: `http://localhost:8080/api/health`

---

## 5. REST API Summary

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/api/health` | Health & service status diagnostics |
| `GET` | `/api/documents` | Retrieve all documents |
| `POST` | `/api/documents` | Create document from template or blank |
| `GET` | `/api/documents/{id}` | Retrieve document AST by ID |
| `PUT` | `/api/documents/{id}` | Update document AST content/settings |
| `DELETE`| `/api/documents/{id}` | Delete document |
| `POST` | `/api/documents/{id}/generate-latex` | Generate clean LaTeX source code |
| `POST` | `/api/documents/{id}/compile` | Trigger sandboxed LaTeX compilation |
| `POST` | `/api/documents/{id}/export/docx` | Export document to Word DOCX |
| `POST` | `/api/uploads/pdf` | Upload PDF file for structural reconstruction |

### Standardized Error Format
```json
{
  "timestamp": "2026-09-23T10:00:00Z",
  "status": 400,
  "error": "VALIDATION_ERROR",
  "message": "Title must not exceed 255 characters",
  "path": "/api/documents",
  "traceId": "9e5c46b1-0941-482d-8ad4-b49d6825c0e1"
}
```

---

## 6. What is Implemented in Part 1 vs Part 2

### Part 1 (Current Deliverables Completed)
- [x] Complete Monorepo setup with documentation & docker-compose
- [x] Canonical Document AST model in TypeScript and Java
- [x] Real-time bidirectional converter between Tiptap and AST
- [x] Modular LaTeX Generator with character escaping in TS and Java
- [x] Three-panel resizable desktop editor workspace (Tiptap + Monaco + PDF Preview)
- [x] Panel collapsing & tablet/mobile responsive view switcher
- [x] Tiptap paper page canvas with headings, formatting, lists, alignments, blockquotes, and dividers
- [x] Monaco code editor with dark VS Code theme, JetBrains Mono font, line numbers, and copy action
- [x] PDF Preview component with zoom, fit-to-width/page, navigation, and `pdfUrl` readiness
- [x] Polished Landing Page with interactive preview illustration and CTAs
- [x] Professional Dashboard with sidebar, search, templates, and recent document cards
- [x] Document settings modal (document class, font size, margins, author)
- [x] PDF Upload modal and backend multipart upload endpoint
- [x] Spring Boot REST structure with validation, CORS, and standardized `X-Trace-Id` error handling
- [x] Firebase Cloud storage & auth abstractions with zero local database dependency (no H2 / SQLite)
- [x] Unit and integration tests for backend and frontend build validation

### Part 2 (Future Roadmap)
- [ ] Containerized XeLaTeX / LuaLaTeX rootless Docker compiler service
- [ ] PDF OCR and structural layout analysis to convert uploaded PDFs into Canonical AST
- [ ] DOCX generation via Apache POI / docx4j
- [ ] Firebase Authentication (Google OAuth & Email/Password)
- [ ] Cloud Firestore live sync and collaboration cursors
- [ ] Version history and rollback snapshots
- [ ] Template marketplace & community sharing
