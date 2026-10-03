'use client';

import { useQuery } from '@tanstack/react-query';
import { rentalsApi, RentalApiError } from './api';

export const rentalKeys = {
  list: ['rentals', 'list'] as const,
  detail: (id: string) => ['rentals', 'detail', id] as const,
};
function retry(failureCount: number, error: Error) {
  if (error instanceof RentalApiError && error.status >= 400 && error.status < 500) return false;
  return failureCount < 1;
}
export function useRentalList() {
  return useQuery({ queryKey: rentalKeys.list, queryFn: ({ signal }) => rentalsApi.list(signal), retry });
}
export function useRental(id: string) {
  return useQuery({ queryKey: rentalKeys.detail(id), queryFn: ({ signal }) => rentalsApi.find(id, signal), retry });
}
