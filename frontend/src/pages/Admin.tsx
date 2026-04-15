import React from 'react'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { adminApi } from '../api'
import { BarChart3, Users, CheckCircle2, XCircle, Clock, Loader2, Shield } from 'lucide-react'
import toast from 'react-hot-toast'

export default function Admin() {
  const queryClient = useQueryClient()

  const { data: metrics } = useQuery({
    queryKey: ['admin-metrics'],
    queryFn: adminApi.getMetrics,
    refetchInterval: 10000,
  })

  const { data: usersPage } = useQuery({
    queryKey: ['admin-users'],
    queryFn: () => adminApi.listUsers(),
  })

  const roleMutation = useMutation({
    mutationFn: ({ id, role }: { id: string; role: string }) => adminApi.updateUserRole(id, role),
    onSuccess: () => {
      toast.success('Role updated')
      queryClient.invalidateQueries({ queryKey: ['admin-users'] })
    },
  })

  const MetricCard = ({ label, value, icon, color }: {
    label: string; value: number | null | undefined; icon: React.ReactNode; color: string
  }) => (
    <div className="card flex items-center gap-4">
      <div className={`w-12 h-12 rounded-xl ${color} flex items-center justify-center`}>
        {icon}
      </div>
      <div>
        <p className="text-2xl font-display font-bold text-white">{value ?? '—'}</p>
        <p className="text-sm text-ink-400">{label}</p>
      </div>
    </div>
  )

  return (
    <div className="p-8 max-w-6xl">
      <div className="flex items-center gap-3 mb-8">
        <Shield size={24} className="text-signal" />
        <h1 className="font-display font-bold text-3xl text-white">Admin Dashboard</h1>
      </div>

      {/* Metrics */}
      <div className="grid grid-cols-2 lg:grid-cols-3 xl:grid-cols-6 gap-4 mb-8">
        <MetricCard label="Total Jobs" value={metrics?.totalJobs} icon={<BarChart3 size={20} className="text-white" />} color="bg-signal/30" />
        <MetricCard label="Queued" value={metrics?.queuedJobs} icon={<Clock size={20} className="text-amber-light" />} color="bg-amber/20" />
        <MetricCard label="Processing" value={metrics?.processingJobs} icon={<Loader2 size={20} className="text-signal-light animate-spin" />} color="bg-signal/20" />
        <MetricCard label="Completed" value={metrics?.completedJobs} icon={<CheckCircle2 size={20} className="text-wave-light" />} color="bg-wave/20" />
        <MetricCard label="Failed" value={metrics?.failedJobs} icon={<XCircle size={20} className="text-red-400" />} color="bg-red-500/20" />
        <MetricCard label="Avg Duration" value={metrics?.avgDurationSec ? Math.round(metrics.avgDurationSec) : null} icon={<Clock size={20} className="text-ink-300" />} color="bg-ink-600/50" />
      </div>

      {/* Users table */}
      <div className="card p-0 overflow-hidden">
        <div className="px-5 py-4 border-b border-ink-700/40">
          <h2 className="font-display font-semibold text-white flex items-center gap-2">
            <Users size={18} className="text-ink-300" />
            Users ({usersPage?.totalElements ?? 0})
          </h2>
        </div>
        <table className="w-full">
          <thead>
            <tr className="border-b border-ink-700/40">
              <th className="text-left text-xs font-medium text-ink-400 px-5 py-3">Email</th>
              <th className="text-left text-xs font-medium text-ink-400 px-4 py-3">Name</th>
              <th className="text-left text-xs font-medium text-ink-400 px-4 py-3">Role</th>
              <th className="text-left text-xs font-medium text-ink-400 px-4 py-3">Actions</th>
            </tr>
          </thead>
          <tbody>
            {usersPage?.content?.map((u: any) => (
              <tr key={u.id} className="border-b border-ink-700/30 last:border-0">
                <td className="px-5 py-4 text-sm text-ink-200">{u.email}</td>
                <td className="px-4 py-4 text-sm text-ink-300">{u.fullName || '—'}</td>
                <td className="px-4 py-4">
                  <span className={`text-xs font-medium px-2.5 py-1 rounded-full ${
                    u.role === 'ADMIN'
                      ? 'bg-signal/20 text-signal-light border border-signal/30'
                      : 'bg-ink-700 text-ink-300'
                  }`}>
                    {u.role}
                  </span>
                </td>
                <td className="px-4 py-4">
                  <select
                    defaultValue={u.role}
                    onChange={e => roleMutation.mutate({ id: u.id, role: e.target.value })}
                    className="text-xs bg-ink-700 border border-ink-600 text-ink-200 rounded-lg px-2 py-1 focus:outline-none focus:ring-1 focus:ring-signal/40"
                  >
                    <option value="USER">USER</option>
                    <option value="ADMIN">ADMIN</option>
                  </select>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  )
}
