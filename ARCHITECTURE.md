# Architecture — VoxScribe AI Audio Transcriber

## System Overview

```
┌─────────────────────────────────────────────────────────────┐
│                        Browser Client                        │
│                  React + TypeScript + Vite                   │
└──────────────────────────┬──────────────────────────────────┘
                           │ HTTPS / REST
                           ▼
┌─────────────────────────────────────────────────────────────┐
│                    Spring Boot 3 API                         │
│                                                             │
│  ┌──────────┐  ┌──────────┐  ┌──────────┐  ┌──────────┐   │
│  │   Auth   │  │  Jobs    │  │Transcript│  │  Admin   │   │
│  │Controller│  │Controller│  │Controller│  │Controller│   │
│  └────┬─────┘  └────┬─────┘  └────┬─────┘  └────┬─────┘   │
│       │              │              │              │         │
│  ┌────▼─────┐  ┌─────▼──────────────▼─────┐       │        │
│  │AuthService│  │   Job/Transcript Service  │       │        │
│  └────┬─────┘  └─────┬──────────────┬─────┘       │        │
│       │              │              │              │        │
│       └──────────────┼──────────────┘──────────────┘        │
│                      │                                       │
│              ┌───────▼──────┐                                │
│              │  JobWorker   │ ← @Scheduled(2s poll)          │
│              │  (Async)     │                                │
│              └───────┬──────┘                                │
│                      │                                       │
│              ┌───────▼──────┐                                │
│              │ Transcription│                                │
│              │  Provider    │                                │
│              │  (Spring AI) │                                │
│              └──────────────┘                                │
└──────┬───────────────┬───────────────┬────────────────────┘
       │               │               │
       ▼               ▼               ▼
  PostgreSQL        Redis           MinIO (S3)
  (primary DB)    (job queue       (file storage)
                   + cache)
```

## Job Processing Flow

```
User Uploads File
      │
      ▼
1. POST /api/jobs
   ├── Validate file (type, size, rate limit)
   ├── Upload to MinIO → storage_key
   ├── INSERT transcription_jobs (status=QUEUED)
   └── LPUSH redis:transcription:jobs:queue {jobId}

2. JobWorker (@Scheduled every 2s)
   ├── BRPOP queue (blocking, 1s timeout)
   ├── UPDATE job SET status=PROCESSING
   ├── Download file stream from MinIO
   ├── Call TranscriptionProvider.transcribe()
   │   └── [OpenAI Whisper / Mock / etc.]
   ├── Parse result → canonical segments
   ├── INSERT transcripts (plain_text, json_segments)
   └── UPDATE job SET status=DONE, duration_sec=...
       └── On error: retry up to 3x (exponential backoff)
               └── After 3 failures: status=FAILED

3. Frontend polls GET /api/jobs/{id}/status every 2.5s
   └── When DONE, fetches GET /api/jobs/{id}/transcript
```

## Data Model

```
users
  id (UUID PK)
  email (unique)
  password_hash (bcrypt)
  role (USER|ADMIN)
  created_at, updated_at

refresh_tokens
  id (UUID PK)
  user_id → users
  token_hash (SHA-256)
  expires_at

transcription_jobs
  id (UUID PK)
  user_id → users
  filename, original_filename
  mime_type, file_size_bytes
  storage_key (MinIO path)
  language, diarization, timestamps, profanity_filter
  status (QUEUED|PROCESSING|DONE|FAILED)
  error_message, duration_sec
  created_at, updated_at

transcripts
  id (UUID PK)
  job_id → transcription_jobs (unique)
  plain_text (TEXT)
  json_segments (JSONB)
  search_vector (TSVECTOR, generated)
  updated_at

transcript_versions
  id (UUID PK)
  transcript_id → transcripts
  plain_text, json_segments
  created_at
```

## Security Architecture

```
Request
  │
  ▼
JwtAuthenticationFilter
  ├── Extract "Bearer {token}" from Authorization header
  ├── Validate JWT signature (HMAC-SHA256)
  ├── Extract userId, email, role from claims
  └── Set SecurityContextHolder → AuthPrincipal

SecurityFilterChain
  ├── /api/auth/** → permitAll
  ├── /api/admin/** → hasRole('ADMIN')
  └── Everything else → authenticated

Token Lifecycle:
  Access token  → 15 min, stateless JWT
  Refresh token → 7 days, SHA-256 hash stored in DB
  
  On 401: Frontend auto-refreshes via interceptor
  On refresh failure: Redirect to /login
```

## Storage Architecture

```
File Upload Flow:
  Browser → POST multipart/form-data → Spring Boot
         → MinIO (path: audio/{userId}/{uuid}/{filename})
         → presigned URL generated on GET for playback

Security:
  ├── Bucket is PRIVATE (no public access)
  ├── Presigned URLs expire after 60 minutes
  └── Only authenticated job owners can request URLs

Object naming:
  audio/{userId}/{jobId}/{original-filename}
```

## Provider Abstraction

```java
TranscriptionProvider (interface)
  ├── OpenAiWhisperTranscriptionProvider   @ConditionalOnProperty(provider=openai)
  ├── MockTranscriptionProvider            @ConditionalOnProperty(provider=mock)
  └── [Your Custom Provider]               @ConditionalOnProperty(provider=custom)

TranscriptionResult {
  language: String
  durationSec: double
  segments: List<Segment> { start, end, speaker, text }
  plainText: String
}
```

## Canonical Segment Format

```json
{
  "jobId": "uuid",
  "language": "en",
  "durationSec": 123.45,
  "segments": [
    { "start": 0.0, "end": 4.2, "speaker": "SPEAKER_1", "text": "Hello world." },
    { "start": 4.2, "end": 8.0, "speaker": "SPEAKER_2", "text": "How are you?" }
  ],
  "plainText": "Hello world. How are you?"
}
```

## Infrastructure (docker-compose)

```
Service       Port   Notes
─────────────────────────────────────────
postgres      5432   Persistent volume
redis         6379   Job queue + cache
minio         9000   File storage (S3 API)
minio-console 9001   Web UI
backend       8080   Spring Boot
frontend      3000   React (nginx in prod)
```

## Performance Considerations

- **File uploads**: Streamed directly to MinIO (no full file in memory)
- **Transcription**: Async background worker; HTTP request returns immediately
- **Redis queue**: LPUSH/BRPOP for job fanout; simple and low-latency
- **DB indexing**: Composite indexes on (user_id, status), (user_id, created_at)
- **Full-text search**: PostgreSQL `tsvector` with GIN index; no Elasticsearch needed

## Future Improvements

- [ ] WebSocket/SSE for real-time job status (vs polling)
- [ ] True speaker diarization via AssemblyAI or Pyannote
- [ ] Word-level timestamps (from Whisper verbose_json)
- [ ] Chunked upload for very large files (presigned multipart)
- [ ] Virus scanning (ClamAV integration)
- [ ] Billing/quotas system
- [ ] Summary & keywords via Spring AI Chat model
- [ ] Multi-region object storage
