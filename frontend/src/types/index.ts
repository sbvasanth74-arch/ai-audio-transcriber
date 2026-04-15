export interface User {
  id: string;
  email: string;
  fullName: string | null;
  role: 'USER' | 'ADMIN';
  createdAt: string;
}

export interface AuthTokens {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresIn: number;
}

export interface Job {
  id: string;
  filename: string;
  originalFilename: string;
  mimeType: string;
  fileSizeBytes: number;
  language: string | null;
  diarization: boolean;
  timestamps: boolean;
  profanityFilter: boolean;
  status: 'QUEUED' | 'PROCESSING' | 'DONE' | 'FAILED';
  errorMessage: string | null;
  durationSec: number | null;
  audioUrl: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface JobStatus {
  id: string;
  status: Job['status'];
  errorMessage: string | null;
  durationSec: number | null;
}

export interface Segment {
  start: number;
  end: number;
  speaker: string | null;
  text: string;
}

export interface Transcript {
  id: string;
  jobId: string;
  plainText: string;
  segments: Segment[];
  updatedAt: string;
}

export interface TranscriptVersion {
  id: string;
  plainText: string;
  createdAt: string;
}

export interface AdminMetrics {
  totalJobs: number;
  queuedJobs: number;
  processingJobs: number;
  completedJobs: number;
  failedJobs: number;
  avgDurationSec: number | null;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export type ExportFormat = 'txt' | 'srt' | 'vtt' | 'json';
