import React, { useState, useRef, useCallback } from 'react'
import { Upload, X, FileAudio, Globe, Users, Clock, Filter } from 'lucide-react'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { jobApi } from '../api'
import toast from 'react-hot-toast'
import clsx from 'clsx'

const LANGUAGES = [
  { code: 'auto', label: 'Auto-detect' },
  { code: 'en', label: 'English' },
  { code: 'es', label: 'Spanish' },
  { code: 'fr', label: 'French' },
  { code: 'de', label: 'German' },
  { code: 'zh', label: 'Chinese' },
  { code: 'ja', label: 'Japanese' },
  { code: 'pt', label: 'Portuguese' },
  { code: 'ru', label: 'Russian' },
  { code: 'ar', label: 'Arabic' },
  { code: 'hi', label: 'Hindi' },
]

interface Props {
  onClose: () => void
}

export default function UploadModal({ onClose }: Props) {
  const [file, setFile] = useState<File | null>(null)
  const [dragging, setDragging] = useState(false)
  const [progress, setProgress] = useState(0)
  const [language, setLanguage] = useState('auto')
  const [diarization, setDiarization] = useState(false)
  const [timestamps, setTimestamps] = useState(true)
  const [profanityFilter, setProfanityFilter] = useState(false)
  const fileRef = useRef<HTMLInputElement>(null)
  const queryClient = useQueryClient()

  const mutation = useMutation({
    mutationFn: () => jobApi.create(file!, {
      language: language === 'auto' ? undefined : language,
      diarization,
      timestamps,
      profanityFilter,
      onProgress: setProgress,
    } as any),
    onSuccess: () => {
      toast.success('Job created! Transcription in progress.')
      queryClient.invalidateQueries({ queryKey: ['jobs'] })
      onClose()
    },
    onError: (err: any) => {
      toast.error(err.response?.data?.message || 'Upload failed')
      setProgress(0)
    },
  })

  const handleDrop = useCallback((e: React.DragEvent) => {
    e.preventDefault()
    setDragging(false)
    const f = e.dataTransfer.files[0]
    if (f) setFile(f)
  }, [])

  const formatSize = (bytes: number) => {
    if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
    return `${(bytes / (1024 * 1024)).toFixed(1)} MB`
  }

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4">
      <div className="absolute inset-0 bg-black/60 backdrop-blur-sm" onClick={onClose} />
      
      <div className="relative bg-ink-800 border border-ink-700 rounded-2xl w-full max-w-lg shadow-2xl animate-slide-up">
        {/* Header */}
        <div className="flex items-center justify-between px-6 py-4 border-b border-ink-700">
          <h2 className="font-display font-semibold text-lg text-white">New Transcription</h2>
          <button onClick={onClose} className="btn-ghost p-2 -mr-2">
            <X size={18} />
          </button>
        </div>

        <div className="p-6 space-y-5">
          {/* Drop zone */}
          <div
            className={clsx(
              'border-2 border-dashed rounded-xl p-8 text-center cursor-pointer transition-all duration-200',
              dragging ? 'border-signal bg-signal/10' : 'border-ink-600 hover:border-ink-500 hover:bg-ink-700/30',
              file && 'border-wave/50 bg-wave/5'
            )}
            onDragOver={e => { e.preventDefault(); setDragging(true) }}
            onDragLeave={() => setDragging(false)}
            onDrop={handleDrop}
            onClick={() => !file && fileRef.current?.click()}
          >
            <input
              ref={fileRef}
              type="file"
              className="hidden"
              accept="audio/*,video/mp4,video/webm"
              onChange={e => e.target.files?.[0] && setFile(e.target.files[0])}
            />

            {file ? (
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-3">
                  <div className="w-10 h-10 rounded-lg bg-wave/20 flex items-center justify-center">
                    <FileAudio size={20} className="text-wave" />
                  </div>
                  <div className="text-left">
                    <p className="text-sm font-medium text-ink-100 truncate max-w-48">{file.name}</p>
                    <p className="text-xs text-ink-400">{formatSize(file.size)}</p>
                  </div>
                </div>
                <button
                  onClick={e => { e.stopPropagation(); setFile(null) }}
                  className="p-1.5 hover:bg-ink-600 rounded-lg transition-colors"
                >
                  <X size={14} className="text-ink-400" />
                </button>
              </div>
            ) : (
              <>
                <Upload size={28} className="text-ink-500 mx-auto mb-3" />
                <p className="text-sm font-medium text-ink-300">Drop your file here or click to browse</p>
                <p className="text-xs text-ink-500 mt-1">MP3, WAV, M4A, MP4, WebM · Max 500MB</p>
              </>
            )}
          </div>

          {/* Options */}
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="label flex items-center gap-1.5">
                <Globe size={13} /> Language
              </label>
              <select
                value={language}
                onChange={e => setLanguage(e.target.value)}
                className="input text-sm"
              >
                {LANGUAGES.map(l => (
                  <option key={l.code} value={l.code}>{l.label}</option>
                ))}
              </select>
            </div>
            <div className="space-y-2 pt-6">
              <Toggle icon={<Users size={13} />} label="Speaker diarization" checked={diarization} onChange={setDiarization} />
              <Toggle icon={<Clock size={13} />} label="Timestamps" checked={timestamps} onChange={setTimestamps} />
              <Toggle icon={<Filter size={13} />} label="Profanity filter" checked={profanityFilter} onChange={setProfanityFilter} />
            </div>
          </div>

          {/* Progress bar */}
          {mutation.isPending && progress > 0 && (
            <div>
              <div className="flex justify-between text-xs text-ink-400 mb-1.5">
                <span>Uploading...</span>
                <span>{progress}%</span>
              </div>
              <div className="h-1.5 bg-ink-700 rounded-full overflow-hidden">
                <div
                  className="h-full bg-gradient-to-r from-signal to-wave rounded-full transition-all duration-300"
                  style={{ width: `${progress}%` }}
                />
              </div>
            </div>
          )}

          {/* Submit */}
          <button
            onClick={() => mutation.mutate()}
            disabled={!file || mutation.isPending}
            className="btn-primary w-full justify-center"
          >
            {mutation.isPending ? (
              <div className="flex gap-0.5 items-end h-4">
                {[1,2,3].map(i => <span key={i} className="waveform-bar" style={{ height: '10px' }} />)}
              </div>
            ) : (
              <>Start Transcription</>
            )}
          </button>
        </div>
      </div>
    </div>
  )
}

function Toggle({ icon, label, checked, onChange }: {
  icon: React.ReactNode
  label: string
  checked: boolean
  onChange: (v: boolean) => void
}) {
  return (
    <label className="flex items-center gap-2 cursor-pointer group">
      <div
        onClick={() => onChange(!checked)}
        className={clsx(
          'w-8 h-4 rounded-full transition-colors duration-200 relative flex-shrink-0',
          checked ? 'bg-signal' : 'bg-ink-600'
        )}
      >
        <div className={clsx(
          'absolute top-0.5 w-3 h-3 rounded-full bg-white transition-transform duration-200',
          checked ? 'translate-x-4' : 'translate-x-0.5'
        )} />
      </div>
      <span className="text-xs text-ink-300 group-hover:text-ink-200 transition-colors flex items-center gap-1">
        {icon} {label}
      </span>
    </label>
  )
}
