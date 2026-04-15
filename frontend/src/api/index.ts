import api from './client';
import { AuthTokens, Job, JobStatus, Transcript, TranscriptVersion, AdminMetrics, ExportFormat } from '../types';

// Auth
export const authApi = {
  register: (email: string, password: string, fullName?: string) =>
    api.post<AuthTokens>('/auth/register', { email, password, fullName }).then(r => r.data),

  login: (email: string, password: string) =>
    api.post<AuthTokens>('/auth/login', { email, password }).then(r => r.data),

  logout: () => api.post('/auth/logout'),
};

// Users
export const userApi = {
  getMe: () => api.get('/users/me').then(r => r.data),
  updateMe: (data: { fullName?: string }) => api.put('/users/me', data).then(r => r.data),
};

// Jobs
export const jobApi = {
  create: (file: File, opts: {
    language?: string;
    diarization?: boolean;
    timestamps?: boolean;
    profanityFilter?: boolean; onProgress?: (percent: number) => void;
  }) => {
    const formData = new FormData();
    formData.append('file', file);
    if (opts.language) formData.append('language', opts.language);
    formData.append('diarization', String(opts.diarization ?? false));
    formData.append('timestamps', String(opts.timestamps ?? true));
    formData.append('profanityFilter', String(opts.profanityFilter ?? false));
    return api.post<Job>('/jobs', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
      onUploadProgress: opts.onProgress ? 
        (e: { loaded: number; total?: number }) => opts.onProgress!(Math.round((e.loaded * 100) / (e.total ?? 1))) : undefined,
    } as any).then(r => r.data);
  },

  list: (params?: {
    status?: string;
    language?: string;
    from?: string;
    to?: string;
    page?: number;
    size?: number;
  }) => api.get('/jobs', { params }).then(r => r.data),

  get: (id: string) => api.get<Job>(`/jobs/${id}`).then(r => r.data),

  getStatus: (id: string) => api.get<JobStatus>(`/jobs/${id}/status`).then(r => r.data),

  delete: (id: string) => api.delete(`/jobs/${id}`),

  getTranscript: (id: string) => api.get<Transcript>(`/jobs/${id}/transcript`).then(r => r.data),

  updateTranscript: (id: string, data: { plainText: string; segments?: any[] }) =>
    api.put<Transcript>(`/jobs/${id}/transcript`, data).then(r => r.data),

  getVersions: (id: string) =>
    api.get<TranscriptVersion[]>(`/jobs/${id}/transcript/versions`).then(r => r.data),

  export: (id: string, format: ExportFormat) =>
    api.get(`/jobs/${id}/export`, {
      params: { format },
      responseType: format === 'json' ? 'json' : 'blob',
    }).then(r => r.data),
};

// Admin
export const adminApi = {
  getMetrics: () => api.get<AdminMetrics>('/admin/metrics').then(r => r.data),
  listUsers: (page = 0, size = 20) =>
    api.get('/admin/users', { params: { page, size } }).then(r => r.data),
  updateUserRole: (id: string, role: string) =>
    api.patch(`/admin/users/${id}/role`, { role }).then(r => r.data),
};


