# Reverse Overleaf Architecture Specification

## 1. Executive Summary

"Reverse Overleaf" is a web platform designed to invert the traditional LaTeX learning curve. Instead of writing raw TeX markup by hand or relying on clumsy HTML-to-LaTeX converters, Reverse Overleaf introduces a **Canonical Document AST** that acts as the single source of truth for:
- Interactive WYSIWYG editing (Tiptap)
- Deterministic LaTeX source generation (Monaco Editor)
- Cloud sandboxed compilation to PDF (XeLaTeX / LuaLaTeX)
- High-fidelity PDF preview and export (PDF / TeX / DOCX)

## 2. Core Architecture & Data Flow

```
                      +-----------------------------+
                      |   Interactive Rich Canvas   |
                      |          (Tiptap)           |
                      +--------------+--------------+
                                     |
                                     | Event-driven Bidirectional
                                     | Serializer / Deserializer
                                     v
                      +-----------------------------+
                      |    Canonical Document AST   |
                      |   (JSON Source of Truth)    |
                      +--------------+--------------+
                                     |
                                     v
                      +-----------------------------+
                      |       LaTeX Generator       |
                      |  (Escaping, Macros, Preamble|
                      +--------------+--------------+
                                     |
                +--------------------+--------------------+
                |                                         |
                v                                         v
   +--------------------------+             +--------------------------+
   |   Monaco LaTeX Editor    |             |  Sandboxed TeX Compiler  |
   |   (Editable Source)      |             |  (XeLaTeX / LuaLaTeX)    |
   +--------------------------+             +-------------+------------+
                                                          |
                                                          v
                                            +--------------------------+
                                            |       PDF Document       |
                                            +-------------+------------+
                                                          |
                                                          v
                                            +--------------------------+
                                            |   Live PDF Preview Pane  |
                                            +--------------------------+
```

## 3. Storage Abstraction (Zero Local DB Dependency)

In accordance with production cloud principles, the application does not use embedded databases like H2 or SQLite. All state is mediated through service contracts:
- `DocumentStorageService`: Persists canonical documents (Cloud Firestore adapter with local memory cache).
- `FileStorageService`: Stores uploaded PDFs, generated PDFs, and exported files (Firebase Storage adapter).
- `AuthService`: Identity management and session verification (Firebase Auth).

## 4. Security & Sandboxing Boundary

- **No client-side LaTeX execution**: TeX engines can run arbitrary system commands if unconstrained (`\write18`). LaTeX compilation must run exclusively in a sandboxed, rootless Docker container with `-no-shell-escape` and memory/CPU limits.
- **Strict AST Validation**: Incoming document updates are parsed through Zod (frontend) and Jakarta Validation / custom validators (backend) before TeX generation.
