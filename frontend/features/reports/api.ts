import type {
  DateFilter, EquipmentCategory, EquipmentReportRecord, EquipmentSummary, IncomeReportRecord,
  IncomeSummary, PaginationFilter, PaymentReportRecord, PaymentSummary, RentalReportRecord, RentalSummary, ReportPage,
} from './types';

export class ReportApiError extends Error {
  constructor(message: string, public readonly status: number) {
    super(message);
    this.name = 'ReportApiError';
  }
}

async function request<T>(endpoint: string, filters: object, signal?: AbortSignal): Promise<T> {
  const params = new URLSearchParams();
  for (const [key, value] of Object.entries(filters)) {
    if (value !== undefined && value !== null && value !== '') params.set(key, String(value));
  }
  let response: Response;
  try {
    response = await fetch(`/api/v1/reports/${endpoint}?${params}`, {
      cache: 'no-store',
      signal: signal ? AbortSignal.any([signal, AbortSignal.timeout(15_000)]) : AbortSignal.timeout(15_000),
    });
  } catch (error) {
    if (signal?.aborted) throw error;
    throw new ReportApiError('No pudimos conectar con el servidor. Intenta de nuevo.', 0);
  }
  if (!response.ok) {
    const body: unknown = await response.json().catch(() => null);
    const message = body && typeof body === 'object' && 'message' in body && typeof body.message === 'string'
      ? body.message : null;
    if (response.status === 401 || response.status === 403) {
      throw new ReportApiError('No tienes permiso para consultar los reportes.', response.status);
    }
    if (response.status === 404) throw new ReportApiError('El cliente no existe.', 404);
    throw new ReportApiError(
      response.status === 400 && message ? message : 'No pudimos cargar el reporte. Intenta de nuevo.', response.status,
    );
  }
  return response.json() as Promise<T>;
}

export const reportsApi = {
  equipment: (filters: PaginationFilter & { category: EquipmentCategory; days?: number }, signal?: AbortSignal) =>
    request<ReportPage<EquipmentReportRecord, EquipmentSummary>>('equipment', filters, signal),
  rentalsByClient: (filters: PaginationFilter & { clientId: string }, signal?: AbortSignal) =>
    request<ReportPage<RentalReportRecord, RentalSummary>>('rentals-by-client', filters, signal),
  receivedPayments: (filters: DateFilter, signal?: AbortSignal) =>
    request<ReportPage<PaymentReportRecord, PaymentSummary>>('received-payments', filters, signal),
  pendingBalances: (filters: PaginationFilter & { clientId?: string }, signal?: AbortSignal) =>
    request<ReportPage<RentalReportRecord, RentalSummary>>('pending-balances', filters, signal),
  income: (filters: DateFilter, signal?: AbortSignal) =>
    request<ReportPage<IncomeReportRecord, IncomeSummary>>('income', filters, signal),
};
