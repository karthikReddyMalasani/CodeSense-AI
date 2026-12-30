# CodeSense AI

Repository-aware code intelligence for Spring Boot and multi-language repositories.

## Overview

CodeSense AI ingests ZIP or GitHub repositories, extracts AST and dependency information, stores code-aware chunks in PGVector, and produces grounded RAG answers and architecture diagrams. The existing React, JWT authentication, Spring Boot, JavaParser, Mermaid, and repository workflows are preserved.

## Team Structure

| Member | Role | Ownership |
|--------|------|-----------|
| Reddy Prasanna | Frontend Developer / UI-UX | React Frontend |
| Vishwa | Backend Developer / Spring Boot | Backend APIs & Repository Management |
| **Karthik (Bob)** | **AI Engineer** | **AI Engine — RAG, Embeddings, LLM** |
| Prashanthi | Code Intelligence Engineer | Parser / Analyzer |
| Vishnu | DevOps & QA | Testing / CI-CD / Docker |

## Features

- 🔐 JWT-based authentication
- 📁 Project & repository management
- 📦 ZIP repository upload + GitHub import
- 🤖 AI chatbot per repository (RAG pipeline)
- 🔍 Hybrid semantic and PostgreSQL full-text search with PGVector
- 💡 Code explanation, README & API docs generation
- 🌐 13 languages: Java, Python, JS, TS, C, C++, C#, Go, Rust, PHP, Ruby, Kotlin, Swift
- 📊 Source-derived HLD, LLD, ER diagrams, dependency graphs, and code metrics
- 🧠 Configurable Qwen, Ollama, Groq, and compatibility providers
- ⚡ Separate FastAPI service for BGE-M3 embeddings and reranking

## Quick Start (5 minutes)

### Prerequisites

- Java 21
- Node.js 18+
- Maven at `C:\Users\Karth\apache-maven-3.9.9\bin\mvn.cmd` (or on PATH)

### Step 1 — Database (pick one)

**Option A — Neon.tech (free cloud, recommended):**
1. Sign up at https://neon.tech (GitHub login, no credit card)
2. Create a project, copy the connection string
3. In the SQL editor run: `CREATE EXTENSION IF NOT EXISTS vector;`

**Option B — Local Docker:**
```bash
docker compose -f docker-compose.dev.yml up -d
```

### Step 2 — Configure an AI provider

Choose hosted Qwen through an OpenAI-compatible endpoint, a local Ollama/Qwen endpoint, or Groq fallback. Hosted Hugging Face inference is not assumed to be unlimited.

### Step 3 — Configure environment

```powershell
Copy-Item .env.example .env
# Open .env and set:
#   LLM_PROVIDER=qwen
#   LLM_MODEL=Qwen/Qwen2.5-Coder-7B-Instruct
#   AI_SERVICE_URL=http://localhost:8001
#   EMBEDDING_MODEL=BAAI/bge-m3
#   GROQ_API_KEY=optional_fallback_key
#   DATABASE_URL=jdbc:postgresql://...  (Neon URL or localhost)
#   DATABASE_USERNAME=...
#   DATABASE_PASSWORD=...
#   JWT_SECRET=<run: [Convert]::ToBase64String((1..64|%{[byte](Get-Random -Max 256)}))>
```

### Step 4 — Start the backend

```powershell
cd backend
& "C:\Users\Karth\apache-maven-3.9.9\bin\mvn.cmd" spring-boot:run
```

Backend: http://localhost:8080  
Swagger: http://localhost:8080/swagger-ui.html

### Step 5 — Start the frontend

```powershell
cd frontend
npm install
npm run dev
```

Frontend: http://localhost:3000

### Step 6 — Try the app

1. Register → Login → Create Project
2. Upload a ZIP or import a GitHub repo
3. Go to **AI Chat** → ask *"How does authentication work?"*
4. Try **Code Explanation**, **README Generator**, **Search**

---

## AI Provider

| Variable | Default | Description |
|----------|---------|-------------|
| `LLM_PROVIDER` | `qwen` | Primary provider: `qwen`, `ollama`, or `groq` |
| `LLM_MODEL` | `Qwen/Qwen2.5-Coder-7B-Instruct` | OpenAI-compatible Qwen model |
| `LLM_ENDPOINT` | AI service URL | Optional OpenAI-compatible endpoint |
| `OLLAMA_ENDPOINT` | `http://localhost:11434` | Local Ollama-compatible endpoint |
| `HF_TOKEN` | empty | Hugging Face token for supported hosted endpoints |
| `GROQ_API_KEY` | empty | Groq fallback API key |
| `AI_SERVICE_URL` | `http://localhost:8001` | FastAPI AI service |
| `EMBEDDING_MODEL` | `BAAI/bge-m3` | BGE-M3 embedding model |
| `EMBEDDING_DIMENSION` | `1024` | Configured embedding dimension |
| `RERANKER_MODEL` | `BAAI/bge-reranker-v2-m3` | Optional reranker |
| `RERANKER_ENABLED` | `false` | Enable reranking |

---

## Running Tests

```powershell
cd backend
JAVA_HOME=/path/to/jdk21 ./mvnw test
# Expected: Tests run: 118, Failures: 0, Errors: 0
```

---

## Docker (full stack)

```bash
docker compose up --build
# Frontend: http://localhost:3000
# Backend:  http://localhost:8080
# AI service: http://localhost:8001
# Prometheus: http://localhost:9090
# Grafana:    http://localhost:3001
```

---

## Project Structure

```
codesense-ai/
├── backend/          # Spring Boot — TM2 (auth, project, repo) + TM3 (AI)
│   └── src/main/java/com/codesense/
│       ├── ai/       # RAG, LLM (Gemini/Mock), embeddings, PGVector
│       ├── auth/     # JWT, Spring Security
│       ├── parser/   # JavaParser, regex multi-lang, JGraphT, PlantUML
│       ├── project/  # Project CRUD
│       └── repository/ # ZIP upload, GitHub clone, file indexing
├── ai-service/       # FastAPI — BGE-M3, Qwen/Groq/Ollama generation, RAG
├── frontend/         # React 18 + Vite — 14 pages
├── docs/             # Architecture, API, RAG, parser, deployment docs
├── test-data/        # Sample repos for testing
├── docker/           # Postgres init, Prometheus, Grafana configs
├── .github/          # CI/CD pipeline
├── .env.example      # Environment variable template
└── docker-compose.yml
```

---

## Environment Variables

| Variable | Required | Description |
|----------|----------|-------------|
| `DATABASE_URL` | ✅ | PostgreSQL JDBC URL |
| `DATABASE_USERNAME` | ✅ | DB username |
| `DATABASE_PASSWORD` | ✅ | DB password |
| `JWT_SECRET` | ✅ | 64+ char base64 secret |
| `LLM_PROVIDER` | optional | default: `qwen` |
| `LLM_MODEL` | optional | default: `Qwen/Qwen2.5-Coder-7B-Instruct` |
| `AI_SERVICE_URL` | optional | default: `http://localhost:8001` |
| `EMBEDDING_MODEL` | optional | default: `BAAI/bge-m3` |
| `EMBEDDING_DIMENSION` | optional | default: `1024` |
| `HF_TOKEN` | optional | Hosted Hugging Face token |
| `GROQ_API_KEY` | optional | Groq fallback key |
| `GITHUB_ACCESS_TOKEN` | optional | For private GitHub repos |
| `UPLOAD_DIR` | optional | default: `./uploads` |
| `MAX_UPLOAD_SIZE_MB` | optional | default: `100` |

---

## Documentation

| Doc | Description |
|-----|-------------|
| [docs/architecture.md](docs/architecture.md) | System architecture |
| [docs/api.md](docs/api.md) | REST API reference |
| [docs/ai-architecture.md](docs/ai-architecture.md) | AI engine design |
| [docs/rag-pipeline.md](docs/rag-pipeline.md) | RAG pipeline |
| [docs/parser.md](docs/parser.md) | Parser module |
| [docs/tree-sitter.md](docs/tree-sitter.md) | Multi-language parsing |
| [docs/database.md](docs/database.md) | Database schema |
| [docs/deployment.md](docs/deployment.md) | Deployment guide |
| [docs/testing.md](docs/testing.md) | Testing strategy |
| [docs/monitoring.md](docs/monitoring.md) | Monitoring setup |
| [AGENTS.md](AGENTS.md) | AI project context (IBM Bob) |
