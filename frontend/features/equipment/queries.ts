'use client';

import { useQuery } from '@tanstack/react-query';

import { equipmentApi, EquipmentApiError } from './api';

export const equipmentKeys = {
  all: ['equipment'] as const,
  list: ['equipment', 'list'] as const,
  detail: (id: string) => ['equipment', 'detail', id] as const,
};

function retryEquipmentQuery(failureCount: number, error: Error) {
  if (error instanceof EquipmentApiError && error.status >= 400 && error.status < 500) return false;
  return failureCount < 1;
}

export function useEquipmentList() {
  return useQuery({
    queryKey: equipmentKeys.list,
    queryFn: ({ signal }) => equipmentApi.list(signal),
    retry: retryEquipmentQuery,
  });
}

export function useEquipment(id: string) {
  return useQuery({
    queryKey: equipmentKeys.detail(id),
    queryFn: ({ signal }) => equipmentApi.find(id, signal),
    retry: retryEquipmentQuery,
  });
}
