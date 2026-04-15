import React, { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { Plus, Search, FileAudio, ChevronLeft, ChevronRight, Filter } from 'lucide-react'
import { jobApi } from '../api'
import { Job } from '../types'
import StatusBadge from '../components/StatusBadge'
import UploadModal from '../components/UploadModal'
import { format, formatDistanceToNow } from 'date-fns'

export default function Dashboard() {
  const navigate = useNavigate()
  const [showUpload, setShowUpload] = useState(false)
  const [page, setPage] = useState(0)
  const [statusFilter, setStatusFilter] = useState('')

  const { data, isLoading } = useQuery({
    queryKey: ['jobs', page, statusFilter],
    queryFn: () => jobApi.list({ page, size: 10, status: statusFilter || undefined }),
    refetchInterval: (query) => {
      // Poll if any jobs are processing
      const jobs: Job[] = query.state.data?.content ?? []
      const hasActive = jobs.some(j => j.status === 'QUEUED' || j.status === 'PROCESSING')
      return hasActive ? 3000 : false
    },
  })

  const jobs: Job[] = data?.content ?? []
  const totalPages = data?.totalPages ?? 0

  const formatDuration = (sec: number | null) => {
    if (!sec) return '—'
    const m = Math.floor(sec / 60)
    const s = Math.floor(sec % 60)
    return m > 0 ? `${m}m ${s}s` : `${s}s`
  }

  const formatSize = (bytes: number) => {
    if (!bytes) return '—'
    return `${(bytes / (1024 * 1024)).toFixed(1)} MB`
  }

  return (
    <div className="p-8 max-w-6xl">
      {/* Header */}
      <div className="flex items-center justify-between mb-8">
        <div>
          <h1 className="font-display font-bold text-3xl text-white">Transcriptions</h1>
          <p className="text-ink-400 mt-1">Manage and view your audio transcriptions</p>
        </div>
        <button onClick={() => setShowUpload(true)} className="btn-primary">
          <Plus size={18} />
          New Transcription
        </button>
      </div>

      {/* Filters */}
      <div className="flex items-center gap-3 mb-6">
        <div className="flex items-center gap-2">
          <Filter size={14} className="text-ink-400" />
          <span className="text-sm text-ink-400">Status:</span>
        </div>
        {['', 'QUEUED', 'PROCESSING', 'DONE', 'FAILED'].map(s => (
          <button
            key={s}
            onClick={() => { setStatusFilter(s); setPage(0) }}
            className={`px-3 py-1.5 rounded-lg text-xs font-medium transition-all ${
              statusFilter === s
                ? 'bg-signal/20 text-signal-light border border-signal/30'
                : 'text-ink-400 hover:text-ink-200 hover:bg-ink-700/50 border border-transparent'
            }`}
          >
            {s || 'All'}
          </button>
        ))}
      </div>

      {/* Table */}
      {isLoading ? (
        <div className="card">
          {[1,2,3,4,5].map(i => (
            <div key={i} className="flex items-center gap-4 py-4 border-b border-ink-700/40 last:border-0 animate-pulse">
              <div className="w-8 h-8 rounded-lg bg-ink-700" />
              <div className="flex-1">
                <div className="h-4 bg-ink-700 rounded w-48 mb-2" />
                <div className="h-3 bg-ink-700/60 rounded w-24" />
              </div>
              <div className="h-5 bg-ink-700 rounded-full w-20" />
            </div>
          ))}
        </div>
      ) : jobs.length === 0 ? (
        <div className="card flex flex-col items-center justify-center py-16 text-center">
          <div className="w-14 h-14 rounded-2xl bg-ink-700/60 flex items-center justify-center mb-4">
            <FileAudio size={28} className="text-ink-400" />
          </div>
          <h3 className="font-medium text-ink-200 mb-1">No transcriptions yet</h3>
          <p className="text-sm text-ink-400 mb-5">Upload your first audio or video file to get started</p>
          <button onClick={() => setShowUpload(true)} className="btn-primary">
            <Plus size={16} />
            Upload a file
          </button>
        </div>
      ) : (
        <div className="card p-0 overflow-hidden">
          <table className="w-full">
            <thead>
              <tr className="border-b border-ink-700/60">
                <th className="text-left text-xs font-medium text-ink-400 px-5 py-3.5">File</th>
                <th className="text-left text-xs font-medium text-ink-400 px-4 py-3.5">Status</th>
                <th className="text-left text-xs font-medium text-ink-400 px-4 py-3.5">Language</th>
                <th className="text-left text-xs font-medium text-ink-400 px-4 py-3.5">Duration</th>
                <th className="text-left text-xs font-medium text-ink-400 px-4 py-3.5">Size</th>
                <th className="text-left text-xs font-medium text-ink-400 px-4 py-3.5">Created</th>
              </tr>
            </thead>
            <tbody>
              {jobs.map(job => (
                <tr
                  key={job.id}
                  onClick={() => navigate(`/jobs/${job.id}`)}
                  className="border-b border-ink-700/30 last:border-0 hover:bg-ink-700/20 cursor-pointer transition-colors"
                >
                  <td className="px-5 py-4">
                    <div className="flex items-center gap-3">
                      <div className="w-8 h-8 rounded-lg bg-ink-700/60 flex items-center justify-center flex-shrink-0">
                        <FileAudio size={15} className="text-ink-300" />
                      </div>
                      <div>
                        <p className="text-sm font-medium text-ink-100 truncate max-w-48">
                          {job.originalFilename}
                        </p>
                        <p className="text-xs text-ink-500 font-mono">{job.id.slice(0, 8)}</p>
                      </div>
                    </div>
                  </td>
                  <td className="px-4 py-4">
                    <StatusBadge status={job.status} />
                  </td>
                  <td className="px-4 py-4">
                    <span className="text-sm text-ink-300">{job.language?.toUpperCase() || '—'}</span>
                  </td>
                  <td className="px-4 py-4">
                    <span className="text-sm text-ink-300">{formatDuration(job.durationSec)}</span>
                  </td>
                  <td className="px-4 py-4">
                    <span className="text-sm text-ink-300">{formatSize(job.fileSizeBytes)}</span>
                  </td>
                  <td className="px-4 py-4">
                    <span className="text-sm text-ink-400" title={format(new Date(job.createdAt), 'PPpp')}>
                      {formatDistanceToNow(new Date(job.createdAt), { addSuffix: true })}
                    </span>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>

          {/* Pagination */}
          {totalPages > 1 && (
            <div className="flex items-center justify-between px-5 py-3.5 border-t border-ink-700/40">
              <span className="text-xs text-ink-400">
                Page {page + 1} of {totalPages} · {data?.totalElements} total
              </span>
              <div className="flex gap-1.5">
                <button
                  onClick={() => setPage(p => p - 1)}
                  disabled={page === 0}
                  className="btn-ghost p-2 disabled:opacity-30"
                >
                  <ChevronLeft size={16} />
                </button>
                <button
                  onClick={() => setPage(p => p + 1)}
                  disabled={page >= totalPages - 1}
                  className="btn-ghost p-2 disabled:opacity-30"
                >
                  <ChevronRight size={16} />
                </button>
              </div>
            </div>
          )}
        </div>
      )}

      {showUpload && <UploadModal onClose={() => setShowUpload(false)} />}
    </div>
  )
}
