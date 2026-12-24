'use client';

import { useQuery } from '@tanstack/react-query';

import { useAuth } from '@/features/auth/auth-context';

import { usersApi } from './api';

export const userKeys = {
  all: ['users'] as const,
  list: ['users', 'list'] as const,
  detail: (id: string) => ['users', 'detail', id] as const,
};

export function useUserList() {
  const { canManageUsers } = useAuth();
  return useQuery({ queryKey: userKeys.list, queryFn: ({ signal }) => usersApi.list(signal), enabled: canManageUsers, retry: false });
}

export function useUser(id: string) {
  const { canManageUsers } = useAuth();
  return useQuery({
    queryKey: userKeys.detail(id), queryFn: ({ signal }) => usersApi.get(id, signal), enabled: canManageUsers, retry: false,
  });
}
