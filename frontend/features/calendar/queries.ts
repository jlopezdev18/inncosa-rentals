'use client';
import { useQuery } from '@tanstack/react-query';
import { CalendarApiError, fetchCalendar } from './api';
import type { CalendarFilters } from './types';

export const calendarKeys = { all: ['calendar'] as const, events: (filters: CalendarFilters) => ['calendar', filters] as const };
export function useCalendar(filters: CalendarFilters) {
  return useQuery({ queryKey: calendarKeys.events(filters), queryFn: ({ signal }) => fetchCalendar(filters, signal),
    enabled: Boolean(filters.from && filters.to && filters.types.length),
    retry: (count, error) => !(error instanceof CalendarApiError && error.status >= 400 && error.status < 500) && count < 1,
    refetchInterval: 60_000,
  });
}
