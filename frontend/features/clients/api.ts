import type { Client, ClientRequest } from './types';

const clientsUrl = '/api/v1/clients';

export class ClientApiError extends Error {
  constructor(message: string, public readonly status: number) {
    super(message);
    this.name = 'ClientApiError';
  }
}

async function request<T>(url: string, options: RequestInit = {}): Promise<T> {
  let response: Response;
  try {
    response = await fetch(url, {
      ...options,
      cache: 'no-store',
      headers: { 'Content-Type': 'application/json', ...options.headers },
      signal: options.signal
        ? AbortSignal.any([options.signal, AbortSignal.timeout(15_000)])
        : AbortSignal.timeout(15_000),
    });
  } catch (error) {
    if (options.signal?.aborted) throw error;
    throw new ClientApiError('No pudimos conectar con el servidor. Intenta de nuevo.', 0);
  }

  if (!response.ok) {
    const body: unknown = await response.json().catch(() => null);
    const message = body && typeof body === 'object' && 'message' in body && typeof body.message === 'string'
      ? body.message : null;
    if (response.status === 404) throw new ClientApiError('El cliente no existe.', 404);
    if (response.status === 401 || response.status === 403) {
      throw new ClientApiError('No tienes permiso para realizar esta operación.', response.status);
    }
    throw new ClientApiError(
      response.status === 400 && message ? message : 'No pudimos completar la operación. Intenta de nuevo.',
      response.status,
    );
  }
  return response.json() as Promise<T>;
}

export const clientsApi = {
  list: (search: string, signal?: AbortSignal) =>
    request<Client[]>(`${clientsUrl}?${new URLSearchParams({ search })}`, { signal }),
  find: (id: string, signal?: AbortSignal) =>
    request<Client>(`${clientsUrl}/${encodeURIComponent(id)}`, { signal }),
  create: (values: ClientRequest) =>
    request<Client>(clientsUrl, { method: 'POST', body: JSON.stringify(values) }),
  update: (id: string, values: ClientRequest) =>
    request<Client>(`${clientsUrl}/${encodeURIComponent(id)}`, { method: 'PUT', body: JSON.stringify(values) }),
};
