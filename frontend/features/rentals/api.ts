import type { Rental, RentalRequest, Payment, PaymentRequest, RentalExtension, ExtensionRequest } from './types';

const url = '/api/v1/rentals';
export class RentalApiError extends Error {
  constructor(message: string, public readonly status: number) {
    super(message);
    this.name = 'RentalApiError';
  }
}
async function request<T>(path: string, options: RequestInit = {}): Promise<T> {
  let response: Response;
  try {
    response = await fetch(path, {
      ...options, cache: 'no-store',
      headers: { 'Content-Type': 'application/json', ...options.headers },
      signal: options.signal ? AbortSignal.any([options.signal, AbortSignal.timeout(15_000)]) : AbortSignal.timeout(15_000),
    });
  } catch (error) {
    if (options.signal?.aborted) throw error;
    throw new RentalApiError('No pudimos conectar con el servidor. Intenta de nuevo.', 0);
  }
  if (!response.ok) {
    const body: unknown = await response.json().catch(() => null);
    const message = body && typeof body === 'object' && 'message' in body && typeof body.message === 'string' ? body.message : null;
    if (response.status === 401 || response.status === 403) {
      throw new RentalApiError('No tienes permiso para realizar esta operación.', response.status);
    }
    throw new RentalApiError(message ?? 'No pudimos completar la operación. Intenta de nuevo.', response.status);
  }
  return response.json() as Promise<T>;
}
export const rentalsApi = {
  list: (signal?: AbortSignal) => request<Rental[]>(url, { signal }),
  find: (id: string, signal?: AbortSignal) => request<Rental>(`${url}/${encodeURIComponent(id)}`, { signal }),
  create: (values: RentalRequest) => request<Rental>(url, { method: 'POST', body: JSON.stringify(values) }),
  update: (id: string, values: RentalRequest) => request<Rental>(`${url}/${encodeURIComponent(id)}`, { method: 'PUT', body: JSON.stringify(values) }),
  confirm: (id: string) => request<Rental>(`${url}/${encodeURIComponent(id)}/confirm`, { method: 'POST' }),
  pay: (id: string, values: PaymentRequest) => request<Payment>(`${url}/${encodeURIComponent(id)}/payments`, { method: 'POST', body: JSON.stringify(values) }),
  voidPayment: (id: string, paymentId: string, reason: string) => request<Payment>(`${url}/${encodeURIComponent(id)}/payments/${encodeURIComponent(paymentId)}/void`, { method: 'POST', body: JSON.stringify({ reason }) }),
  extend: (id: string, itemId: string, values: ExtensionRequest) => request<RentalExtension>(`${url}/${encodeURIComponent(id)}/items/${encodeURIComponent(itemId)}/extensions`, { method: 'POST', body: JSON.stringify(values) }),
};
