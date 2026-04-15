# 🎙️ VoxScribe — AI Audio Transcriber

A production-ready, full-stack speech-to-text platform built with **Spring Boot 3 + Spring AI** and **React + TypeScript**.

Upload audio/video files, transcribe them with optional speaker diarization and timestamps, edit transcripts, and export in multiple formats.

---

## ✨ Features

- **Upload & Transcribe** — MP3, WAV, M4A, MP4, WebM (up to 500MB)
- **Job Queue** — Async processing via Redis queue with retries
- **Transcript Editor** — Edit transcripts in-browser with autosave + version history
- **Export** — `.txt`, `.srt`, `.vtt`, `.json`
- **Speaker Diarization** — Color-coded speakers (provider-dependent)
- **Timestamps** — Click a timestamp to seek audio
- **Full-text Search** — PostgreSQL `tsvector` search
- **Auth** — JWT access/refresh tokens, role-based (USER/ADMIN)
- **Admin Dashboard** — System metrics, user management
- **Provider Abstraction** — Swap OpenAI/Azure/Mock with one env var
- **Swagger UI** — Full API documentation at `/swagger-ui.html`

---

## 🚀 Quick Start (Docker Compose)

### 1. Clone and configure

```bash
git clone <repo>
cd ai-audio-transcriber
cp .env.example .env
```

Edit `.env` and set at minimum:
```
OPENAI_API_KEY=sk-...        # For real transcription
JWT_SECRET=your-32-char-secret
```

### 2. Start all services

```bash
docker compose up -d
```

This boots:
- **PostgreSQL** on port 5432
- **Redis** on port 6379
- **MinIO** on port 9000 (S3-compatible storage) + console on 9001
- **Backend API** on port 8080
- **Frontend** on port 3000

### 3. Access the app

| Service     | URL                                |
|-------------|-------------------------------------|
| Frontend    | http://localhost:3000               |
| API         | http://localhost:8080               |
| Swagger UI  | http://localhost:8080/swagger-ui.html |
| MinIO Console | http://localhost:9001             |

---

## 🛠️ Local Development

### Backend

```bash
cd backend
# Start dependencies only
docker compose up postgres redis minio -d

# Run Spring Boot
./mvnw spring-boot:run
```

### Frontend

```bash
cd frontend
npm install
npm run dev
# Runs on http://localhost:3000
```

---

## ⚙️ Environment Variables

See [.env.example](.env.example) for all variables with descriptions.

### Key variables:

| Variable | Description | Default |
|----------|-------------|---------|
| `OPENAI_API_KEY` | OpenAI API key for Whisper | — |
| `TRANSCRIPTION_PROVIDER` | `openai` or `mock` | `openai` |
| `JWT_SECRET` | Min 32 chars random string | — |
| `MAX_UPLOAD_MB` | Max file size in MB | `500` |
| `RATE_LIMIT_JOBS_PER_DAY` | Jobs per user per day | `10` |

---

## 🤖 Transcription Provider Configuration

### OpenAI Whisper (default)

```env
TRANSCRIPTION_PROVIDER=openai
OPENAI_API_KEY=sk-...
```

The app uses OpenAI's `whisper-1` model via Spring AI. Supports language selection and timestamped segments.

> **Note:** Diarization (speaker identification) is **not natively supported** by Whisper. When diarization is enabled, the app returns single-speaker segments. Future improvement: use AssemblyAI or pyAnnotate for true diarization.

### Mock Provider (testing/dev)

```env
TRANSCRIPTION_PROVIDER=mock
```

Returns pre-defined segments with 2 speakers and 2-second delay. No API key needed.

### Adding a new provider

1. Implement `TranscriptionProvider` interface
2. Add `@ConditionalOnProperty(name = "transcription.provider", havingValue = "myprovider")`
3. Set `TRANSCRIPTION_PROVIDER=myprovider`

---

## 🧪 Testing

```bash
cd backend

# Unit tests
./mvnw test -Dtest="*Test"

# Integration tests (requires Docker for Testcontainers)
./mvnw test -Dtest="*IntegrationTest"

# All tests
./mvnw verify
```

---

## 📁 Project Structure

```
ai-audio-transcriber/
├── backend/
│   ├── src/main/java/com/transcriber/
│   │   ├── auth/          # JWT auth, refresh tokens
│   │   ├── users/         # User management
│   │   ├── uploads/       # S3/MinIO storage
│   │   ├── jobs/          # Job creation, worker, queue
│   │   ├── transcription/ # Provider abstraction
│   │   ├── transcripts/   # Editing, versioning, export
│   │   ├── admin/         # Metrics, user admin
│   │   └── common/        # Config, exceptions, error handling
│   └── src/main/resources/
│       ├── db/migration/  # Flyway SQL migrations
│       └── application.yml
├── frontend/
│   └── src/
│       ├── api/           # Axios client + API functions
│       ├── components/    # Shared UI components
│       ├── pages/         # Route pages
│       ├── store/         # Auth context
│       └── types/         # TypeScript types
├── docker-compose.yml
├── .env.example
├── README.md
└── ARCHITECTURE.md
```

---

## 🔒 Security Notes

- Passwords hashed with BCrypt (strength 12)
- Refresh tokens stored as SHA-256 hashes in DB
- Files accessed via short-lived presigned URLs (60min) — bucket is never public
- JWT access tokens expire in 15 minutes
- File type validated server-side (MIME type check)
- Rate limiting: 10 jobs/day per user (configurable)
- CORS configured for specific origins only
