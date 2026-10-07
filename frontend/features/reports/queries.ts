'use client';

import { useQuery } from '@tanstack/react-query';
import { reportsApi, ReportApiError } from './api';

export const reportKeys = {
  all: ['reports'] as const,
  report: (name: string, filters: object) => ['reports', name, filters] as const,
};

function retry(failureCount: number, error: Error) {
  if (error instanceof ReportApiError && error.status >= 400 && error.status < 500) return false;
  return failureCount < 1;
}

export function useEquipmentReport(filters: Parameters<typeof reportsApi.equipment>[0], enabled: boolean) {
  return useQuery({ queryKey: reportKeys.report('equipment', filters),
    queryFn: ({ signal }) => reportsApi.equipment(filters, signal), enabled, retry });
}
export function useClientRentalsReport(filters: Parameters<typeof reportsApi.rentalsByClient>[0]) {
  return useQuery({ queryKey: reportKeys.report('rentals-by-client', filters),
    queryFn: ({ signal }) => reportsApi.rentalsByClient(filters, signal), enabled: Boolean(filters.clientId), retry });
}
export function usePaymentsReport(filters: Parameters<typeof reportsApi.receivedPayments>[0], enabled: boolean) {
  return useQuery({ queryKey: reportKeys.report('received-payments', filters),
    queryFn: ({ signal }) => reportsApi.receivedPayments(filters, signal), enabled, retry });
}
export function useBalancesReport(filters: Parameters<typeof reportsApi.pendingBalances>[0]) {
  return useQuery({ queryKey: reportKeys.report('pending-balances', filters),
    queryFn: ({ signal }) => reportsApi.pendingBalances(filters, signal), retry });
}
export function useIncomeReport(filters: Parameters<typeof reportsApi.income>[0], enabled: boolean) {
  return useQuery({ queryKey: reportKeys.report('income', filters),
    queryFn: ({ signal }) => reportsApi.income(filters, signal), enabled, retry });
}
