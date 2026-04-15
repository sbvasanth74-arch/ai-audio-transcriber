import React, { useState } from 'react'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { User, Mail, Calendar, Shield, Save, Loader2 } from 'lucide-react'
import { useAuth } from '../store/auth'
import { userApi } from '../api'
import toast from 'react-hot-toast'
import { format } from 'date-fns'

export default function Profile() {
  const { user, refreshUser } = useAuth()
  const [fullName, setFullName] = useState(user?.fullName || '')
  const queryClient = useQueryClient()

  const mutation = useMutation({
    mutationFn: () => userApi.updateMe({ fullName }),
    onSuccess: async () => {
      await refreshUser()
      toast.success('Profile updated')
    },
    onError: () => toast.error('Failed to update'),
  })

  return (
    <div className="p-8 max-w-2xl">
      <h1 className="font-display font-bold text-3xl text-white mb-8">Profile</h1>

      <div className="space-y-5">
        {/* Info card */}
        <div className="card space-y-4">
          <h2 className="font-display font-semibold text-white">Account Info</h2>

          <div className="flex items-center gap-3 p-3 bg-ink-700/40 rounded-xl">
            <Mail size={16} className="text-ink-400 flex-shrink-0" />
            <div>
              <p className="text-xs text-ink-500">Email</p>
              <p className="text-sm text-ink-200">{user?.email}</p>
            </div>
          </div>

          <div className="flex items-center gap-3 p-3 bg-ink-700/40 rounded-xl">
            <Shield size={16} className="text-ink-400 flex-shrink-0" />
            <div>
              <p className="text-xs text-ink-500">Role</p>
              <span className={`text-xs font-medium px-2 py-0.5 rounded-full ${
                user?.role === 'ADMIN' 
                  ? 'bg-signal/20 text-signal-light border border-signal/30'
                  : 'bg-ink-600 text-ink-300'
              }`}>
                {user?.role}
              </span>
            </div>
          </div>

          {user?.createdAt && (
            <div className="flex items-center gap-3 p-3 bg-ink-700/40 rounded-xl">
              <Calendar size={16} className="text-ink-400 flex-shrink-0" />
              <div>
                <p className="text-xs text-ink-500">Member since</p>
                <p className="text-sm text-ink-200">{format(new Date(user.createdAt), 'MMMM d, yyyy')}</p>
              </div>
            </div>
          )}
        </div>

        {/* Edit card */}
        <div className="card space-y-4">
          <h2 className="font-display font-semibold text-white">Edit Profile</h2>

          <div>
            <label className="label flex items-center gap-1.5">
              <User size={13} /> Full name
            </label>
            <input
              type="text"
              value={fullName}
              onChange={e => setFullName(e.target.value)}
              placeholder="Your full name"
              className="input"
            />
          </div>

          <button
            onClick={() => mutation.mutate()}
            disabled={mutation.isPending}
            className="btn-primary"
          >
            {mutation.isPending ? <Loader2 size={16} className="animate-spin" /> : <Save size={16} />}
            Save changes
          </button>
        </div>
      </div>
    </div>
  )
}
