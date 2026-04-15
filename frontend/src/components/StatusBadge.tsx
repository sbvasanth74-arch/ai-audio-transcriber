import React from 'react'
import { Loader2, CheckCircle2, XCircle, Clock } from 'lucide-react'
import { Job } from '../types'

interface Props {
  status: Job['status']
  size?: 'sm' | 'md'
}

export default function StatusBadge({ status, size = 'md' }: Props) {
  const config = {
    QUEUED: {
      className: 'badge-queued',
      icon: <Clock size={11} />,
      label: 'Queued',
    },
    PROCESSING: {
      className: 'badge-processing',
      icon: <Loader2 size={11} className="animate-spin" />,
      label: 'Processing',
    },
    DONE: {
      className: 'badge-done',
      icon: <CheckCircle2 size={11} />,
      label: 'Done',
    },
    FAILED: {
      className: 'badge-failed',
      icon: <XCircle size={11} />,
      label: 'Failed',
    },
  }

  const { className, icon, label } = config[status]

  return (
    <span className={className}>
      {icon}
      {label}
    </span>
  )
}
