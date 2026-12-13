# ChattamGPT — AI-Based Legal Information Assistant

ChattamGPT is a full-stack legal information platform that helps users upload legal documents, search and understand their contents, ask grounded questions, preserve source citations, continue conversations, submit feedback, and generate PDF reports.

The project combines **React, Spring Boot, PostgreSQL, Apache PDFBox/Tika, and generative AI APIs**. Its main retrieval approach is **PageIndex**, a structure-aware, vectorless retrieval design that searches hierarchical document nodes instead of embedding text into a vector database.

> **Important:** ChattamGPT is an educational AI information assistant, not a licensed lawyer or a substitute for professional legal advice.

## Table of Contents

- [Key Features](#key-features)
- [How the System Works](#how-the-system-works)
- [Technology Stack](#technology-stack)
- [Project Structure](#project-structure)
- [Database Design](#database-design)
- [User Roles](#user-roles)
- [PageIndex and Retrieval](#pageindex-and-retrieval)
- [AI and Grounding](#ai-and-grounding)
- [REST API](#rest-api)
- [Environment Variables](#environment-variables)
- [Local Setup](#local-setup)
- [Docker Setup](#docker-setup)
- [Running Tests](#running-tests)
- [Example Usage](#example-usage)
- [Security and Privacy](#security-and-privacy)
- [Known Limitations](#known-limitations)
- [Troubleshooting](#troubleshooting)
- [Disclaimer](#disclaimer)

## Key Features

### Document Management
- Upload PDF or DOCX files up to 25 MB.
- Store the original file and maintain document ownership.
- Extract PDF text page by page with Apache PDFBox.
- Extract DOCX text with Apache Tika.
- Split documents into searchable pages.
- Track processing states: `UPLOADED`, `PROCESSING`, `READY`, and `FAILED`.
- View and delete documents.

### Structure-Aware Legal QA
- Ask general legal questions or questions grounded in selected uploaded documents.
- Search document headings, sections, chapters, subsections, paragraphs, and page content.
- Rank relevant evidence without embeddings or a vector database.
- Send retrieved evidence to the AI provider with a low-temperature grounding prompt.
- Return a direct answer, summary, confidence level, disclaimer, and citations.
- Validate generated citations before saving them.

### Conversations and Citations
- Automatically create a conversation for the first question.
- Continue an existing conversation using its conversation ID.
- Persist user and assistant messages.
- Record the document, page, section, and quoted text for citations.
- Browse, reopen, and delete conversation history.

### Reports and Feedback
- Submit helpful or not-helpful feedback for answers.
- Generate downloadable PDF reports for conversations.
- Store and list previously generated reports.

### Administration
- View all registered users.
- Delete users and their dependent records.
- View platform analytics, including document and message counts.
- Track ready, failed, helpful, and not-helpful data points.

## How the System Works

```text
Browser
  │
  ▼
React + Vite frontend
  │ REST/JSON + JWT bearer token
  ▼
Spring Boot backend
  ├── JWT authentication and role authorization
  ├── Document upload and ownership validation
  ├── PDF/DOCX extraction
  ├── PageIndex construction
  ├── Structured evidence retrieval
  ├── Gemini API with Groq fallback
  ├── Conversation and citation persistence
  └── iText PDF report generation
  │
  ├──────────────────────┐
  ▼                      ▼
PostgreSQL             Local file storage
  (metadata and text)    (original documents)
```

### Document Upload and Processing Flow

1. A user uploads a PDF or DOCX file.
2. The backend verifies that the file is non-empty, PDF/DOCX, and no larger than 25 MB.
3. A UUID-prefixed copy of the file is stored in the configured file directory.
4. A document record is created with `UPLOADED` status.
5. Processing begins asynchronously.
6. PDF pages are extracted through PDFBox; DOCX content is extracted through Tika.
7. Page records are saved in PostgreSQL.
8. Heading and section patterns are used to create a hierarchical PageIndex.
9. The document becomes `READY`, or `FAILED` if processing encounters an error.

### Question Answering Flow

1. The frontend sends the question and optional document IDs.
2. The backend creates or loads a conversation owned by the authenticated user.
3. The question and a separate assistant message are persisted.
4. When document context is requested or detected, the backend validates document ownership and searches the PageIndex.
5. Retrieval returns the strongest document evidence items.
6. Evidence is sent to Gemini in a grounding prompt.
7. Gemini is asked to return valid JSON with an answer, summary, confidence, disclaimer, and citations.
8. If Gemini fails, the backend retries through Groq.
9. Citations are validated against the user's allowed documents and existing pages before they are stored.
10. The answer and validated citations are returned to the frontend.

## Technology Stack

### Frontend
- React 19
- Vite 8
- React Router 7
- Axios
- Tailwind CSS 4
- React Hook Form
- Lucide React
- Nginx for container deployment

### Backend
- Java 21
- Spring Boot 3.2.5
- Spring Web
- Spring Security
- Spring Data JPA / Hibernate
- Flyway database migrations
- JWT using JJWT
- Apache PDFBox 3
- Apache Tika 2
- iText 5 for PDF reports
- Lombok

### Data and Infrastructure
- PostgreSQL 16
- Docker and Docker Compose
- REST JSON API
- Local or Docker volume file storage

## Project Structure

```text
mini_project/
├── backend/
│   ├── src/main/java/com/chattamgpt/
│   │   ├── config/          # Security and application configuration
│   │   ├── controller/      # REST API controllers
│   │   ├── dto/             # Request and response records
│   │   ├── entity/          # JPA entities
│   │   ├── enums/           # Roles and status types
│   │   ├── exception/       # Application exceptions and handlers
│   │   ├── repository/      # Spring Data repositories
│   │   ├── security/        # JWT filter and token utilities
│   │   └── service/         # Business, retrieval, and AI services
│   └── src/main/resources/
│       ├── application.yml
│       └── db/migration/    # Flyway V1-V9 migrations
├── frontend/
│   ├── src/
│   │   ├── components/      # Protected routes and workspace layout
│   │   ├── context/         # Authentication state
│   │   ├── pages/           # Landing, chat, documents, reports, and admin pages
│   │   └── services/        # API service modules
│   └── nginx.conf
├── docs/
│   └── ChattamGPT_Complete_Project_Build_Specification.md
├── docker-compose.yml
├── .env.example
└── README.md
```

## Database Design

Flyway migrations create nine groups of application tables.

| Table | Purpose |
|---|---|
| `users` | Accounts, BCrypt passwords, and USER/ADMIN roles |
| `documents` | Uploaded file metadata and processing status |
| `document_pages` | Extracted text for each source page |
| `index_nodes` | Hierarchical document, page, heading, section, and paragraph nodes |
| `conversations` | User-owned chat threads |
| `messages` | User and assistant messages |
| `citations` | Document/page evidence associated with assistant messages |
| `feedback` | Helpful or not-helpful answer ratings |
| `reports` | Metadata for generated PDF reports |

Core relationships:

```text
User 1 ─── * Documents
User 1 ─── * Conversations
Document 1 ─── * DocumentPages
Document 1 ─── * IndexNodes
Conversation 1 ─── * Messages
Message 1 ─── * Citations
Citation ───> Document
Citation ───> DocumentPage/page number
```

Deleting a user or document cascades to its dependent application data where foreign-key constraints permit.

## User Roles

### USER
- Register and log in.
- Upload and manage owned documents.
- Ask general or document-grounded questions.
- View conversations and citations.
- Submit feedback.
- Generate and download PDF reports.

### ADMIN
- Access all authenticated user capabilities.
- View registered users.
- Delete users.
- View analytics for users, documents, conversations, messages, and feedback.

The frontend protects admin routes, and backend admin endpoints require `ROLE_ADMIN`.

## PageIndex and Retrieval

The PageIndex is built as a hierarchical tree:

```text
Document
├── Page 1
│   ├── Preamble/paragraph nodes
│   ├── Chapter or Article node
│   │   ├── Section node
│   │   │   └── Subsection or paragraph node
│   └── Other paragraph nodes
└── Page 2
    └── ...
```

The processing service detects common legal heading patterns such as Article, Section, Chapter, Part, Schedule, numbered headings, and subsection markers. Remaining text is split into safe paragraph chunks.

Retrieval:

1. Normalizes and lowercases the question.
2. Removes common stop words and punctuation.
3. Creates individual terms, stems, and short phrases/bigrams.
4. Searches PageIndex nodes belonging only to the selected or owned documents.
5. Scores matches found in titles and content.
6. Boosts chapter and section nodes.
7. Deduplicates by document, page, and section.
8. Returns up to 10 of the strongest evidence items.

This design avoids storing vector embeddings and does not require a vector database.

## AI and Grounding

### Gemini
Gemini is the primary model provider. The request uses a low temperature and requests JSON output. The system prompt instructs the model to:
- Use only supplied evidence for document-grounded questions.
- Avoid inventing provisions or citations.
- State when evidence is insufficient.
- Use plain language.
- Include the legal-information disclaimer.

### Groq Fallback
If Gemini fails or is not configured, the backend can call Groq with the configured model. If neither provider is usable, the application returns a safe fallback response with `LOW` confidence.

### General Questions
Questions not identified as document-specific use the general-answer path. These responses may use general legal knowledge, but they do not claim to have reviewed an uploaded document unless the user selected one or asked for it explicitly.

## REST API

All endpoints except `/api/auth/**` require `Authorization: Bearer <JWT>`.

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `POST` | `/api/auth/register` | Public | Register a user |
| `POST` | `/api/auth/login` | Public | Authenticate and receive a JWT |
| `GET` | `/api/auth/me` | Authenticated | Get the current user |
| `POST` | `/api/documents/upload` | Authenticated | Upload a PDF or DOCX |
| `GET` | `/api/documents` | Authenticated | List owned documents |
| `GET` | `/api/documents/{id}` | Owner | Get document details |
| `DELETE` | `/api/documents/{id}` | Owner | Delete a document |
| `GET` | `/api/documents/{id}/status` | Owner | Read processing status |
| `GET` | `/api/documents/{id}/pages/{n}` | Owner | Read a page's extracted text |
| `POST` | `/api/legal/query` | Authenticated | Ask a general or grounded question |
| `GET` | `/api/legal/conversations` | Authenticated | List owned conversations |
| `GET` | `/api/legal/conversations/{id}` | Owner | Read messages and citations |
| `DELETE` | `/api/legal/conversations/{id}` | Owner | Delete a conversation |
| `POST` | `/api/feedback` | Authenticated | Submit answer feedback |
| `POST` | `/api/reports/{conversationId}` | Owner | Generate a PDF report |
| `GET` | `/api/reports` | Authenticated | List generated reports |
| `GET` | `/api/admin/users` | Admin | List users |
| `DELETE` | `/api/admin/users/{id}` | Admin | Delete a user |
| `GET` | `/api/admin/analytics` | Admin | Read platform analytics |

### Query Example

```json
POST /api/legal/query

{
  "conversationId": null,
  "question": "What does this document say about termination?",
  "documentIds": [12]
}
```

A response contains the conversation ID, assistant message ID, answer, summary, confidence, disclaimer, and validated citations.

## Environment Variables

Copy `.env.example` before running with Docker:

```powershell
Copy-Item .env.example .env
```

| Variable | Required | Default / Purpose |
|---|---:|---|
| `DB_URL` | Docker/no | JDBC PostgreSQL URL |
| `DB_USERNAME` | Yes | PostgreSQL username |
| `DB_PASSWORD` | Yes | PostgreSQL password |
| `JWT_SECRET` | Yes | Long random signing secret |
| `GEMINI_API_KEY` | Recommended | Google Gemini API key |
| `GEMINI_MODEL` | No | Defaults to `gemini-3.6-flash` |
| `GROQ_API_KEY` | Optional | Groq fallback API key |
| `GROQ_MODEL` | No | Defaults to `llama-3.1-70b-versatile` |
| `FILE_STORAGE_PATH` | No | Local document storage directory |

Never commit real API keys or secrets. If credentials were already committed, rotate them immediately.

## Local Setup

### Prerequisites
- Java 21+
- Maven 3.9+
- Node.js 18+
- PostgreSQL 15+ (16 recommended)
- Docker Desktop, optionally for PostgreSQL or full-stack deployment

### 1. Create the Database

```sql
CREATE DATABASE legalai;
```

The default local JDBC configuration uses port `5433`, matching the Docker compose database mapping:

```text
jdbc:postgresql://localhost:5433/legalai
```

If PostgreSQL runs on the standard local port, set `DB_URL=jdbc:postgresql://localhost:5432/legalai`.

### 2. Configure Backend Variables

PowerShell:

```powershell
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="your_password"
$env:JWT_SECRET="a-long-random-secret-of-at-least-256-bits"
$env:GEMINI_API_KEY="your_gemini_key"
$env:GROQ_API_KEY="your_optional_groq_key"
$env:FILE_STORAGE_PATH="./storage"
```

The JWT secret should be random and kept secret in production.

### 3. Run the Backend

```powershell
cd backend
mvn clean spring-boot:run
```

The backend starts on `http://localhost:8080`.

### 4. Run the Frontend

```powershell
cd frontend
npm install
npm run dev
```

The Vite frontend starts on `http://localhost:5173`.

Open `http://localhost:5173` in a browser.

## Docker Setup

Docker Compose launches PostgreSQL, the backend, and the frontend:

```powershell
Copy-Item .env.example .env
# Edit .env and replace every placeholder or credential
docker compose up --build
```

Service endpoints:

| Service | Address |
|---|---|
| Web application | `http://localhost` |
| Backend API | `http://localhost:8080` |
| PostgreSQL | `localhost:5433` |

Stop the stack:

```powershell
docker compose down
```

Remove PostgreSQL and uploaded-file volumes as well:

```powershell
docker compose down -v
```

## Running Tests

Backend tests:

```powershell
cd backend
mvn test
```

Frontend lint:

```powershell
cd frontend
npm run lint
```

Frontend production build:

```powershell
cd frontend
npm run build
```

Backend test reports are written under `backend/target/surefire-reports`.

## Example Usage

1. Register a user account.
2. Sign in to receive a JWT, stored by the frontend for API requests.
3. Open **Documents** and upload a PDF or DOCX.
4. Wait for the document status to become `READY`.
5. Open **Chat** and ask a document-grounded question.
6. Select or identify the relevant uploaded document.
7. Review the answer, confidence, disclaimer, and citation details.
8. Continue the same conversation or browse it from **History**.
9. Submit feedback.
10. Generate a PDF report from **Reports**.

For administrator accounts, open `/admin` to view users and analytics.

## Security and Privacy

- Passwords are hashed with BCrypt.
- Protected APIs use stateless JWT authentication.
- Tokens expire after 24 hours by default.
- Document, conversation, and page operations validate user ownership.
- Admin routes require `ROLE_ADMIN`.
- Uploaded files receive UUID-prefixed names.
- CSRF protection is disabled because the API uses bearer tokens and is stateless.
- CORS is explicitly configured for local frontend origins.
- Error details are handled centrally through a global exception handler.

Before production deployment:
- Use HTTPS and a reverse proxy.
- Replace all default secrets.
- Restrict CORS origins.
- Add secure file scanning and antivirus controls.
- Add rate limits and request auditing.
- Encrypt or restrict access to stored documents and backups.
- Use a managed secret store.
- Add stronger OCR support for scanned PDFs.

## Known Limitations

- Scanned PDFs may contain no extractable text because OCR is specified in the project design but is not currently a guaranteed processing dependency.
- DOCX pagination is approximated through Tika text and form-feed/chunk boundaries rather than exact print layout.
- Retrieval is lexical rather than semantic and can miss synonyms or paraphrases.
- The implementation does not use embeddings or a vector database.
- General AI answers are jurisdiction-dependent and may require jurisdiction-specific verification.
- Citations depend on the model producing a real document ID and page number.
- Storage is local and should be replaced or protected for a production multi-instance deployment.
- Uploaded file MIME types and size limits are enforced at the application level.

## Troubleshooting

### PostgreSQL Connection Failure
- Verify PostgreSQL is running.
- Confirm `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD`.
- In Docker, use `postgres:5432`; locally, use `localhost:5432` or `localhost:5433` according to your setup.

### Flyway Migration Failure
- Confirm the database user can create tables and indexes.
- Do not manually rename migration files.
- Use a clean development database if migration history is inconsistent.

### Upload Rejected
- Confirm the file is PDF or DOCX.
- Confirm the file size is 25 MB or less.
- Confirm the backend multipart limit is not lower in an override configuration.

### Document Stays Processing or Becomes Failed
- Inspect backend logs.
- Confirm the file storage path exists and is writable.
- Confirm the file can be parsed as PDF or DOCX.

### 401 Unauthorized in the Frontend
- Log in again to obtain a new JWT.
- Confirm the `Authorization: Bearer <token>` header reaches protected endpoints.
- Confirm `JWT_SECRET` has not changed since issuing the token.

### No AI Answer
- Configure a valid `GEMINI_API_KEY` or `GROQ_API_KEY`.
- Confirm outbound internet access.
- Check provider quota, model name, and backend logs.

## Disclaimer

ChattamGPT provides AI-generated legal information for educational purposes only. It does not provide legal advice, represent a lawyer or law firm, establish an attorney-client relationship, or replace advice from a qualified legal professional. Users should verify important statements against authoritative legal sources and seek professional advice for real legal decisions.
