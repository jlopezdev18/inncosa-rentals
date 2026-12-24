import type { AppUser, UserRequest, UserWithTemporaryPassword } from './types';

const usersUrl = '/api/v1/users';

export class UserApiError extends Error {
  constructor(message: string, public readonly status: number) {
    super(message);
    this.name = 'UserApiError';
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
    throw new UserApiError('No pudimos conectar con el servidor. Intenta de nuevo.', 0);
  }
  if (!response.ok) {
    const body: unknown = await response.json().catch(() => null);
    const message = body && typeof body === 'object' && 'message' in body && typeof body.message === 'string'
      ? body.message : null;
    if (response.status === 403) {
      throw new UserApiError(message ?? 'No tienes permiso para gestionar este usuario.', 403);
    }
    throw new UserApiError(
      message && [400, 401, 404, 409].includes(response.status) ? message : 'No pudimos completar la operación. Intenta de nuevo.',
      response.status,
    );
  }
  return response.json() as Promise<T>;
}

const userUrl = (id: string, action = '') => `${usersUrl}/${encodeURIComponent(id)}${action}`;

/** A backend older than the permissions change sends no list; read it as no permissions instead of crashing. */
const normalize = (user: AppUser): AppUser => ({ ...user, permissions: user.permissions ?? [] });
const withUser = async (result: Promise<UserWithTemporaryPassword>) => {
  const value = await result;
  return { ...value, user: normalize(value.user) };
};

export const usersApi = {
  list: async (signal?: AbortSignal) => (await request<AppUser[]>(usersUrl, { signal })).map(normalize),
  get: async (id: string, signal?: AbortSignal) => normalize(await request<AppUser>(userUrl(id), { signal })),
  create: (values: UserRequest) =>
    withUser(request<UserWithTemporaryPassword>(usersUrl, { method: 'POST', body: JSON.stringify(values) })),
  update: async (id: string, values: UserRequest) =>
    normalize(await request<AppUser>(userUrl(id), { method: 'PUT', body: JSON.stringify(values) })),
  deactivate: async (id: string) => normalize(await request<AppUser>(userUrl(id, '/deactivate'), { method: 'POST' })),
  activate: async (id: string) => normalize(await request<AppUser>(userUrl(id, '/activate'), { method: 'POST' })),
  resetPassword: (id: string) => withUser(request<UserWithTemporaryPassword>(userUrl(id, '/reset-password'), { method: 'POST' })),
};
