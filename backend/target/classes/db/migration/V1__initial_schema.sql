-- V1__initial_schema.sql

CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- Users
CREATE TABLE users (
    id          UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    email       VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role        VARCHAR(20) NOT NULL DEFAULT 'USER',
    full_name   VARCHAR(255),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Refresh tokens
CREATE TABLE refresh_tokens (
    id          UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id     UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash  VARCHAR(255) NOT NULL UNIQUE,
    expires_at  TIMESTAMPTZ NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_refresh_tokens_user_id ON refresh_tokens(user_id);
CREATE INDEX idx_refresh_tokens_token_hash ON refresh_tokens(token_hash);

-- Transcription jobs
CREATE TABLE transcription_jobs (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id         UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    filename        VARCHAR(500) NOT NULL,
    original_filename VARCHAR(500) NOT NULL,
    mime_type       VARCHAR(100) NOT NULL,
    file_size_bytes BIGINT,
    storage_key     VARCHAR(1000) NOT NULL,
    language        VARCHAR(10),
    diarization     BOOLEAN NOT NULL DEFAULT FALSE,
    timestamps      BOOLEAN NOT NULL DEFAULT TRUE,
    profanity_filter BOOLEAN NOT NULL DEFAULT FALSE,
    status          VARCHAR(20) NOT NULL DEFAULT 'QUEUED',
    error_message   TEXT,
    duration_sec    DOUBLE PRECISION,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_jobs_user_id ON transcription_jobs(user_id);
CREATE INDEX idx_jobs_status ON transcription_jobs(status);
CREATE INDEX idx_jobs_created_at ON transcription_jobs(created_at DESC);
CREATE INDEX idx_jobs_user_status ON transcription_jobs(user_id, status);

-- Transcripts
CREATE TABLE transcripts (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    job_id          UUID NOT NULL UNIQUE REFERENCES transcription_jobs(id) ON DELETE CASCADE,
    plain_text      TEXT,
    json_segments   JSONB,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    search_vector   TSVECTOR GENERATED ALWAYS AS (to_tsvector('english', COALESCE(plain_text, ''))) STORED
);

CREATE INDEX idx_transcripts_job_id ON transcripts(job_id);
CREATE INDEX idx_transcripts_search ON transcripts USING GIN(search_vector);

-- Transcript versions
CREATE TABLE transcript_versions (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    transcript_id   UUID NOT NULL REFERENCES transcripts(id) ON DELETE CASCADE,
    plain_text      TEXT,
    json_segments   JSONB,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_transcript_versions_transcript_id ON transcript_versions(transcript_id);
