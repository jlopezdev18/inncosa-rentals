'use client';

import { useQuery } from '@tanstack/react-query';

import { clientsApi, ClientApiError } from './api';

export const clientKeys = {
  lists: ['clients', 'list'] as const,
  list: (search: string) => ['clients', 'list', search] as const,
  detail: (id: string) => ['clients', 'detail', id] as const,
};

function retryClientQuery(failureCount: number, error: Error) {
  if (error instanceof ClientApiError && error.status >= 400 && error.status < 500) return false;
  return failureCount < 1;
}

export function useClientList(search: string) {
  return useQuery({
    queryKey: clientKeys.list(search),
    queryFn: ({ signal }) => clientsApi.list(search, signal),
    retry: retryClientQuery,
  });
}

export function useClient(id: string) {
  return useQuery({
    queryKey: clientKeys.detail(id),
    queryFn: ({ signal }) => clientsApi.find(id, signal),
    retry: retryClientQuery,
  });
}
