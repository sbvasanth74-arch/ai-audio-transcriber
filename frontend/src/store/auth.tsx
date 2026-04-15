import React, { createContext, useContext, useState, useEffect } from 'react';
import { User, AuthTokens } from '../types';
import { getTokens, setTokens, clearTokens } from '../api/client';
import { authApi, userApi } from '../api';

interface AuthState {
  user: User | null;
  loading: boolean;
  login: (email: string, password: string) => Promise<void>;
  register: (email: string, password: string, fullName?: string) => Promise<void>;
  logout: () => Promise<void>;
  refreshUser: () => Promise<void>;
}

const AuthContext = createContext<AuthState | null>(null);

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const tokens = getTokens();
    if (tokens) {
      userApi.getMe()
        .then(setUser)
        .catch(() => clearTokens())
        .finally(() => setLoading(false));
    } else {
      setLoading(false);
    }
  }, []);

  const login = async (email: string, password: string) => {
    const tokens = await authApi.login(email, password);
    setTokens(tokens);
    const me = await userApi.getMe();
    setUser(me);
  };

  const register = async (email: string, password: string, fullName?: string) => {
    const tokens = await authApi.register(email, password, fullName);
    setTokens(tokens);
    const me = await userApi.getMe();
    setUser(me);
  };

  const logout = async () => {
    try { await authApi.logout(); } catch {}
    clearTokens();
    setUser(null);
  };

  const refreshUser = async () => {
    const me = await userApi.getMe();
    setUser(me);
  };

  return (
    <AuthContext.Provider value={{ user, loading, login, register, logout, refreshUser }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used within AuthProvider');
  return ctx;
}
