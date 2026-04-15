import React from 'react'
import { Outlet, NavLink, useNavigate } from 'react-router-dom'
import { Mic2, LayoutDashboard, User, Shield, LogOut, Waves } from 'lucide-react'
import { useAuth } from '../store/auth'
import toast from 'react-hot-toast'
import clsx from 'clsx'

export default function Layout() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()

  const handleLogout = async () => {
    await logout()
    toast.success('Logged out')
    navigate('/login')
  }

  return (
    <div className="flex h-screen overflow-hidden">
      {/* Sidebar */}
      <aside className="w-64 flex-shrink-0 flex flex-col bg-ink-800/50 border-r border-ink-700/40 backdrop-blur-sm">
        {/* Logo */}
        <div className="px-6 py-5 border-b border-ink-700/40">
          <div className="flex items-center gap-2.5">
            <div className="w-8 h-8 rounded-lg bg-gradient-to-br from-signal to-wave flex items-center justify-center">
              <Waves size={16} className="text-white" />
            </div>
            <span className="font-display font-bold text-lg text-white">VoxScribe</span>
          </div>
        </div>

        {/* Nav links */}
        <nav className="flex-1 px-3 py-4 space-y-1">
          <NavItem to="/dashboard" icon={<LayoutDashboard size={18} />} label="Dashboard" />
          <NavItem to="/profile" icon={<User size={18} />} label="Profile" />
          {user?.role === 'ADMIN' && (
            <NavItem to="/admin" icon={<Shield size={18} />} label="Admin" />
          )}
        </nav>

        {/* User section */}
        <div className="px-3 py-4 border-t border-ink-700/40">
          <div className="px-3 py-2 mb-1">
            <p className="text-xs text-ink-400 truncate">{user?.email}</p>
            <p className="text-sm font-medium text-ink-200 truncate">{user?.fullName || 'User'}</p>
          </div>
          <button
            onClick={handleLogout}
            className="w-full btn-ghost text-red-400 hover:text-red-300 hover:bg-red-500/10 justify-start"
          >
            <LogOut size={16} />
            Sign out
          </button>
        </div>
      </aside>

      {/* Main content */}
      <main className="flex-1 overflow-auto">
        <Outlet />
      </main>
    </div>
  )
}

function NavItem({ to, icon, label }: { to: string; icon: React.ReactNode; label: string }) {
  return (
    <NavLink
      to={to}
      className={({ isActive }) => clsx(
        'flex items-center gap-3 px-3 py-2.5 rounded-xl text-sm font-medium transition-all duration-150',
        isActive
          ? 'bg-signal/20 text-signal-light border border-signal/20'
          : 'text-ink-300 hover:text-ink-100 hover:bg-ink-700/50'
      )}
    >
      {icon}
      {label}
    </NavLink>
  )
}
