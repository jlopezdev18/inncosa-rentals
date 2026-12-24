import type { Equipment, EquipmentRequest, ManualEquipmentStatus } from './types';

const equipmentUrl = '/api/v1/equipment';

export class EquipmentApiError extends Error {
  constructor(message: string, public readonly status: number) {
    super(message);
    this.name = 'EquipmentApiError';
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
    throw new EquipmentApiError('No pudimos conectar con el servidor. Intenta de nuevo.', 0);
  }

  if (!response.ok) {
    const body: unknown = await response.json().catch(() => null);
    const message = body && typeof body === 'object' && 'message' in body && typeof body.message === 'string'
      ? body.message
      : null;

    if (response.status === 404) {
      throw new EquipmentApiError('La máquina no existe o ya no está disponible.', 404);
    }
    if (response.status === 403 || response.status === 401) {
      throw new EquipmentApiError('No tienes permiso para realizar esta operación.', response.status);
    }
    throw new EquipmentApiError(
      response.status === 400 && message
        ? message
        : 'No pudimos completar la operación. Intenta de nuevo.',
      response.status,
    );
  }

  return response.json() as Promise<T>;
}

export const equipmentApi = {
  list: (signal?: AbortSignal) => request<Equipment[]>(equipmentUrl, { signal }),
  find: (id: string, signal?: AbortSignal) =>
    request<Equipment>(`${equipmentUrl}/${encodeURIComponent(id)}`, { signal }),
  create: (values: EquipmentRequest) =>
    request<Equipment>(equipmentUrl, { method: 'POST', body: JSON.stringify(values) }),
  update: (id: string, values: EquipmentRequest) =>
    request<Equipment>(`${equipmentUrl}/${encodeURIComponent(id)}`, {
      method: 'PUT',
      body: JSON.stringify(values),
    }),
  updateStatus: (id: string, status: ManualEquipmentStatus) =>
    request<Equipment>(`${equipmentUrl}/${encodeURIComponent(id)}/status`, {
      method: 'PATCH',
      body: JSON.stringify({ status }),
    }),
};
