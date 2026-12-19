import { create } from 'zustand';
import { persist } from 'zustand/middleware';
import type { AuthResponse, Role, User } from '../types';

interface AuthState {
  accessToken: string | null;
  refreshToken: string | null;
  user: User | null;
  setSession: (r: AuthResponse) => void;
  setUser: (u: User) => void;
  logout: () => void;
  hasRole: (r: Role) => boolean;
}

export const useAuth = create<AuthState>()(
  persist(
    (set, get) => ({
      accessToken: null,
      refreshToken: null,
      user: null,
      setSession: (r) => set({ accessToken: r.accessToken, refreshToken: r.refreshToken, user: r.user }),
      setUser: (u) => set({ user: u }),
      logout: () => set({ accessToken: null, refreshToken: null, user: null }),
      hasRole: (r) => !!get().user?.roles.includes(r),
    }),
    { name: 'pawcare-auth' },
  ),
);
