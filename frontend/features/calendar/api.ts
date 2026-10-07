import type { CalendarFilters, CalendarResponse } from './types';

export class CalendarApiError extends Error {
  constructor(message: string, public readonly status: number) { super(message); this.name = 'CalendarApiError'; }
}
export async function fetchCalendar(filters: CalendarFilters, signal: AbortSignal): Promise<CalendarResponse> {
  const params = new URLSearchParams({ from: filters.from, to: filters.to });
  if (filters.equipmentId) params.set('equipmentId', filters.equipmentId);
  if (filters.status) params.set('status', filters.status);
  // An empty selection is handled locally; never accidentally request every type.
  params.set('types', filters.types.join(','));
  let response: Response;
  try {
    response = await fetch(`/api/v1/calendar?${params}`, {
      cache: 'no-store', signal: AbortSignal.any([signal, AbortSignal.timeout(15_000)]),
    });
  } catch (error) {
    if (signal.aborted) throw error;
    throw new CalendarApiError('No pudimos conectar con el servidor. Intenta de nuevo.', 0);
  }
  if (!response.ok) {
    const body: unknown = await response.json().catch(() => null);
    const message = body && typeof body === 'object' && 'message' in body && typeof body.message === 'string' ? body.message : null;
    throw new CalendarApiError(response.status === 401 || response.status === 403
      ? 'No tienes permiso para consultar el calendario.' : message ?? 'No pudimos cargar el calendario.', response.status);
  }
  return response.json() as Promise<CalendarResponse>;
}
