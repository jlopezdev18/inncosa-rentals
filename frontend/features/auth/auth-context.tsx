'use client';

import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useRouter } from 'next/navigation';
import { createContext, useCallback, useContext, useMemo } from 'react';

import { disablePushBeforeLogout } from '@/features/notifications/push';

import { authApi } from './api';
import type { CurrentUser, Permission } from './types';

export const authKeys = { me: ['auth', 'me'] as const };

type AuthState = {
  /** Undefined while the first check is running; null when nobody is signed in. */
  user: CurrentUser | null | undefined;
  /** SUPERADMIN and ADMIN manage users. */
  canManageUsers: boolean;
  /** Whether the signed-in user has the permission. The backend checks it again on every request. */
  can: (permission: Permission) => boolean;
  /** The session check failed for a reason other than "not signed in", usually no connection. */
  error: Error | null;
  retry: () => void;
  signedIn: (user: CurrentUser) => void;
  logout: () => Promise<void>;
};

const AuthContext = createContext<AuthState | null>(null);

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const queryClient = useQueryClient();
  const router = useRouter();
  const query = useQuery({
    queryKey: authKeys.me,
    queryFn: ({ signal }) => authApi.me(signal),
    staleTime: 5 * 60_000,
    retry: 1,
  });

  const signedIn = useCallback((user: CurrentUser) => {
    queryClient.setQueryData(authKeys.me, user);
  }, [queryClient]);

  const logout = useCallback(async () => {
    try {
      // While the session still exists: the next person on this device must not get this user's notifications.
      await disablePushBeforeLogout();
      await authApi.logout();
    } finally {
      // Nothing of the previous user's data may stay in memory for the next one.
      queryClient.clear();
      queryClient.setQueryData(authKeys.me, null);
      router.replace('/login');
    }
  }, [queryClient, router]);

  const value = useMemo<AuthState>(() => ({
    user: query.data,
    canManageUsers: query.data?.role === 'SUPERADMIN' || query.data?.role === 'ADMIN',
    // A backend older than the permissions change sends no list; treat it as no permissions instead of crashing.
    can: (permission: Permission) => Boolean(query.data?.permissions?.includes(permission)),
    error: query.data === undefined ? query.error : null,
    retry: () => void query.refetch(),
    signedIn,
    logout,
  }), [query, signedIn, logout]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) throw new Error('useAuth must be used inside AuthProvider');
  return context;
}

/** For screens that only render after AuthGate let them through. */
export function useCurrentUser(): CurrentUser {
  const { user } = useAuth();
  if (!user) throw new Error('useCurrentUser used outside a signed-in screen');
  return user;
}
