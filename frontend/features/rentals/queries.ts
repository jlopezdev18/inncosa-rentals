'use client';

import { useQuery } from '@tanstack/react-query';
import { rentalsApi, RentalApiError } from './api';
import type { AvailabilityWindow } from './types';

export const rentalKeys = {
  list: ['rentals', 'list'] as const,
  detail: (id: string) => ['rentals', 'detail', id] as const,
  availability: (items: AvailabilityWindow[]) => ['rentals', 'availability', items] as const,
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
/**
 * What would stop these machines from being reserved on these dates, checked with the same rule
 * as confirming. It is a preview: the reservation itself is still validated when it is saved.
 */
export function useRentalAvailability(items: AvailabilityWindow[]) {
  return useQuery({
    queryKey: rentalKeys.availability(items),
    queryFn: async ({ signal }) => (await rentalsApi.availability(items, signal)).conflicts,
    enabled: items.length > 0, retry, staleTime: 0,
  });
}
