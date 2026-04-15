import React, { useState, useRef, useEffect } from 'react'
import { useParams, useNavigate } from 'react-router-dom'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import {
  ArrowLeft, Download, Edit3, Save, X, Clock, Users, Play, Pause,
  History, ChevronDown, Loader2, AlertTriangle
} from 'lucide-react'
import { jobApi } from '../api'
import { Transcript, Segment, TranscriptVersion, ExportFormat } from '../types'
import StatusBadge from '../components/StatusBadge'
import toast from 'react-hot-toast'
import { format } from 'date-fns'
import clsx from 'clsx'

const SPEAKER_COLORS = [
  'text-signal-light', 'text-wave-light', 'text-amber-light',
  'text-pink-400', 'text-sky-400', 'text-orange-400',
]

export default function JobDetail() {
  const { id } = useParams<{ id: string }>()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const audioRef = useRef<HTMLAudioElement>(null)
  const [editing, setEditing] = useState(false)
  const [editText, setEditText] = useState('')
  const [playing, setPlaying] = useState(false)
  const [currentTime, setCurrentTime] = useState(0)
  const [showVersions, setShowVersions] = useState(false)
  const [exporting, setExporting] = useState(false)

  const { data: job, isLoading: jobLoading } = useQuery({
    queryKey: ['job', id],
    queryFn: () => jobApi.get(id!),
    refetchInterval: (query) => {
      const status = query.state.data?.status
      return status === 'QUEUED' || status === 'PROCESSING' ? 2500 : false
    },
  })

  const { data: transcript } = useQuery({
    queryKey: ['transcript', id],
    queryFn: () => jobApi.getTranscript(id!),
    enabled: job?.status === 'DONE',
    retry: false,
  })

  const { data: versions } = useQuery({
    queryKey: ['versions', id],
    queryFn: () => jobApi.getVersions(id!),
    enabled: showVersions && job?.status === 'DONE',
  })

  const updateMutation = useMutation({
    mutationFn: (text: string) => jobApi.updateTranscript(id!, { plainText: text }),
    onSuccess: () => {
      toast.success('Transcript saved')
      queryClient.invalidateQueries({ queryKey: ['transcript', id] })
      setEditing(false)
    },
    onError: () => toast.error('Failed to save'),
  })

  useEffect(() => {
    if (transcript?.plainText && !editText) {
      setEditText(transcript.plainText)
    }
  }, [transcript])

  const handleTimeUpdate = () => {
    if (audioRef.current) setCurrentTime(audioRef.current.currentTime)
  }

  const seekTo = (time: number) => {
    if (audioRef.current) {
      audioRef.current.currentTime = time
      audioRef.current.play()
      setPlaying(true)
    }
  }

  const togglePlay = () => {
    if (!audioRef.current) return
    if (playing) audioRef.current.pause()
    else audioRef.current.play()
    setPlaying(!playing)
  }

  const handleExport = async (format: ExportFormat) => {
    setExporting(true)
    try {
      const data = await jobApi.export(id!, format)
      let content: string
      let filename: string
      let type: string

      if (format === 'json') {
        content = JSON.stringify(data, null, 2)
        type = 'application/json'
        filename = 'transcript.json'
      } else {
        const blob = data as Blob
        const url = URL.createObjectURL(blob)
        const a = document.createElement('a')
        a.href = url
        a.download = `transcript.${format}`
        a.click()
        URL.revokeObjectURL(url)
        setExporting(false)
        return
      }

      const blob = new Blob([content], { type })
      const url = URL.createObjectURL(blob)
      const a = document.createElement('a')
      a.href = url; a.download = filename; a.click()
      URL.revokeObjectURL(url)
    } catch {
      toast.error('Export failed')
    } finally {
      setExporting(false)
    }
  }

  const getSpeakerColor = (speaker: string | null) => {
    if (!speaker) return SPEAKER_COLORS[0]
    const num = parseInt(speaker.replace(/\D/g, '') || '0')
    return SPEAKER_COLORS[num % SPEAKER_COLORS.length]
  }

  const formatTime = (sec: number) => {
    const m = Math.floor(sec / 60)
    const s = Math.floor(sec % 60)
    return `${m}:${s.toString().padStart(2, '0')}`
  }

  const isActiveSegment = (seg: Segment) =>
    currentTime >= seg.start && currentTime < seg.end

  if (jobLoading) return (
    <div className="p-8 flex items-center gap-3">
      <Loader2 size={20} className="animate-spin text-ink-400" />
      <span className="text-ink-400">Loading...</span>
    </div>
  )

  if (!job) return null

  return (
    <div className="h-screen flex flex-col overflow-hidden">
      {/* Top bar */}
      <div className="flex-shrink-0 px-6 py-4 border-b border-ink-700/40 bg-ink-800/50 flex items-center justify-between gap-4">
        <div className="flex items-center gap-4 min-w-0">
          <button onClick={() => navigate('/dashboard')} className="btn-ghost p-2 -ml-2">
            <ArrowLeft size={18} />
          </button>
          <div className="min-w-0">
            <h1 className="font-display font-semibold text-white truncate">{job.originalFilename}</h1>
            <div className="flex items-center gap-3 mt-0.5">
              <StatusBadge status={job.status} />
              {job.durationSec && (
                <span className="text-xs text-ink-400 flex items-center gap-1">
                  <Clock size={11} />
                  {Math.floor(job.durationSec / 60)}m {Math.floor(job.durationSec % 60)}s
                </span>
              )}
              {job.diarization && (
                <span className="text-xs text-ink-400 flex items-center gap-1">
                  <Users size={11} /> Diarization
                </span>
              )}
            </div>
          </div>
        </div>

        {/* Actions */}
        {job.status === 'DONE' && (
          <div className="flex items-center gap-2 flex-shrink-0">
            <button onClick={() => setShowVersions(v => !v)} className="btn-ghost text-xs">
              <History size={15} />
              History
            </button>
            {!editing ? (
              <button onClick={() => setEditing(true)} className="btn-secondary text-sm py-2">
                <Edit3 size={15} />
                Edit
              </button>
            ) : (
              <>
                <button onClick={() => setEditing(false)} className="btn-ghost text-sm py-2">
                  <X size={15} /> Cancel
                </button>
                <button
                  onClick={() => updateMutation.mutate(editText)}
                  disabled={updateMutation.isPending}
                  className="btn-primary text-sm py-2"
                >
                  {updateMutation.isPending ? <Loader2 size={15} className="animate-spin" /> : <Save size={15} />}
                  Save
                </button>
              </>
            )}

            {/* Export dropdown */}
            <div className="relative group">
              <button className="btn-primary text-sm py-2" disabled={exporting}>
                {exporting ? <Loader2 size={15} className="animate-spin" /> : <Download size={15} />}
                Export
                <ChevronDown size={14} />
              </button>
              <div className="absolute right-0 top-full mt-1.5 w-36 bg-ink-700 border border-ink-600 rounded-xl shadow-xl opacity-0 group-hover:opacity-100 pointer-events-none group-hover:pointer-events-auto transition-all duration-150 overflow-hidden z-10">
                {(['txt', 'srt', 'vtt', 'json'] as ExportFormat[]).map(f => (
                  <button
                    key={f}
                    onClick={() => handleExport(f)}
                    className="w-full text-left px-3.5 py-2.5 text-sm text-ink-200 hover:bg-ink-600 transition-colors font-mono uppercase text-xs"
                  >
                    .{f}
                  </button>
                ))}
              </div>
            </div>
          </div>
        )}
      </div>

      <div className="flex-1 flex overflow-hidden">
        {/* Main content */}
        <div className="flex-1 flex flex-col overflow-hidden">
          {/* Audio player */}
          {job.audioUrl && (
            <div className="flex-shrink-0 px-6 py-4 border-b border-ink-700/30 bg-ink-800/30">
              <audio
                ref={audioRef}
                src={job.audioUrl}
                onTimeUpdate={handleTimeUpdate}
                onPlay={() => setPlaying(true)}
                onPause={() => setPlaying(false)}
                onEnded={() => setPlaying(false)}
                className="hidden"
              />
              <div className="flex items-center gap-4">
                <button
                  onClick={togglePlay}
                  className="w-10 h-10 rounded-full bg-signal hover:bg-signal-light transition-colors flex items-center justify-center flex-shrink-0"
                >
                  {playing ? <Pause size={18} className="text-white" /> : <Play size={18} className="text-white ml-0.5" />}
                </button>
                <div className="flex-1">
                  <div
                    className="h-2 bg-ink-700 rounded-full cursor-pointer relative group"
                    onClick={e => {
                      if (!audioRef.current) return
                      const rect = e.currentTarget.getBoundingClientRect()
                      const pos = (e.clientX - rect.left) / rect.width
                      seekTo(pos * audioRef.current.duration)
                    }}
                  >
                    <div
                      className="absolute left-0 top-0 h-full bg-gradient-to-r from-signal to-wave rounded-full"
                      style={{ width: audioRef.current ? `${(currentTime / (audioRef.current.duration || 1)) * 100}%` : '0%' }}
                    />
                  </div>
                </div>
                <span className="text-xs font-mono text-ink-400 w-20 text-right">
                  {formatTime(currentTime)} / {audioRef.current ? formatTime(audioRef.current.duration || 0) : '0:00'}
                </span>
              </div>
            </div>
          )}

          {/* Status / transcript */}
          <div className="flex-1 overflow-auto p-6">
            {job.status === 'QUEUED' && (
              <div className="flex flex-col items-center justify-center h-full">
                <div className="flex gap-1 items-end h-10 mb-4">
                  {[1,2,3,4,5].map(i => <span key={i} className="waveform-bar" />)}
                </div>
                <h3 className="font-display font-medium text-ink-200 mb-1">Job Queued</h3>
                <p className="text-sm text-ink-400">Your file is waiting to be processed</p>
              </div>
            )}

            {job.status === 'PROCESSING' && (
              <div className="flex flex-col items-center justify-center h-full">
                <div className="flex gap-1 items-end h-10 mb-4">
                  {[1,2,3,4,5].map(i => <span key={i} className="waveform-bar" />)}
                </div>
                <h3 className="font-display font-medium text-ink-200 mb-1">Transcribing…</h3>
                <p className="text-sm text-ink-400">This may take a moment depending on file length</p>
              </div>
            )}

            {job.status === 'FAILED' && (
              <div className="flex flex-col items-center justify-center h-full">
                <div className="w-12 h-12 rounded-2xl bg-red-500/20 flex items-center justify-center mb-4">
                  <AlertTriangle size={24} className="text-red-400" />
                </div>
                <h3 className="font-display font-medium text-red-300 mb-2">Transcription Failed</h3>
                <p className="text-sm text-ink-400 max-w-sm text-center">{job.errorMessage || 'An unexpected error occurred'}</p>
              </div>
            )}

            {job.status === 'DONE' && transcript && (
              <div className="max-w-3xl">
                {editing ? (
                  <textarea
                    value={editText}
                    onChange={e => setEditText(e.target.value)}
                    className="input min-h-[400px] font-mono text-sm leading-relaxed resize-none"
                  />
                ) : (
                  <div className="space-y-1">
                    {transcript.segments.map((seg, i) => (
                      <div
                        key={i}
                        className={clsx(
                          'flex gap-3 p-3 rounded-xl transition-all duration-200 cursor-pointer group',
                          isActiveSegment(seg) ? 'bg-signal/10 border border-signal/20' : 'hover:bg-ink-700/30'
                        )}
                        onClick={() => seekTo(seg.start)}
                      >
                        <button
                          className="text-xs font-mono text-ink-500 hover:text-signal pt-0.5 flex-shrink-0 w-12 text-right group-hover:text-signal transition-colors"
                        >
                          {formatTime(seg.start)}
                        </button>
                        <div className="flex-1 min-w-0">
                          {seg.speaker && (
                            <span className={clsx('text-xs font-medium mr-2', getSpeakerColor(seg.speaker))}>
                              {seg.speaker}
                            </span>
                          )}
                          <span className="text-sm text-ink-200 leading-relaxed">{seg.text}</span>
                        </div>
                      </div>
                    ))}

                    {transcript.segments.length === 0 && transcript.plainText && (
                      <p className="text-sm text-ink-300 leading-relaxed whitespace-pre-wrap">
                        {transcript.plainText}
                      </p>
                    )}
                  </div>
                )}
              </div>
            )}
          </div>
        </div>

        {/* Version history panel */}
        {showVersions && (
          <div className="w-72 flex-shrink-0 border-l border-ink-700/40 bg-ink-800/30 flex flex-col">
            <div className="flex items-center justify-between px-4 py-3 border-b border-ink-700/40">
              <h3 className="font-medium text-sm text-ink-200">Version History</h3>
              <button onClick={() => setShowVersions(false)} className="p-1 hover:bg-ink-700 rounded">
                <X size={14} className="text-ink-400" />
              </button>
            </div>
            <div className="flex-1 overflow-auto p-3 space-y-2">
              {versions?.map((v: TranscriptVersion) => (
                <div key={v.id} className="p-3 rounded-lg bg-ink-700/40 border border-ink-600/40">
                  <p className="text-xs text-ink-400 mb-1.5">
                    {format(new Date(v.createdAt), 'MMM d, h:mm a')}
                  </p>
                  <p className="text-xs text-ink-300 line-clamp-3">{v.plainText}</p>
                </div>
              ))}
              {versions?.length === 0 && (
                <p className="text-xs text-ink-500 text-center pt-6">No previous versions</p>
              )}
            </div>
          </div>
        )}
      </div>
    </div>
  )
}
