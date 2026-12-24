import type { CurrentUser } from './types';

const authUrl = '/api/v1/auth';

export class AuthApiError extends Error {
  constructor(message: string, public readonly status: number) {
    super(message);
    this.name = 'AuthApiError';
  }
}

async function send(path: string, options: RequestInit = {}): Promise<Response> {
  let response: Response;
  try {
    response = await fetch(`${authUrl}${path}`, {
      ...options,
      cache: 'no-store',
      credentials: 'same-origin',
      headers: { 'Content-Type': 'application/json', ...options.headers },
      signal: options.signal ?? AbortSignal.timeout(15_000),
    });
  } catch (error) {
    if (options.signal?.aborted) throw error;
    throw new AuthApiError('No pudimos conectar con el servidor. Revisa tu conexión e intenta de nuevo.', 0);
  }
  if (!response.ok) {
    const body: unknown = await response.json().catch(() => null);
    const message = body && typeof body === 'object' && 'message' in body && typeof body.message === 'string'
      ? body.message : 'No pudimos completar la operación. Intenta de nuevo.';
    throw new AuthApiError(message, response.status);
  }
  return response;
}

const post = (path: string, body?: unknown) =>
  send(path, { method: 'POST', body: body === undefined ? undefined : JSON.stringify(body) });

export const authApi = {
  /** The signed-in user, or null when there is no valid session. */
  me: async (signal?: AbortSignal): Promise<CurrentUser | null> => {
    try {
      return await (await send('/me', { signal })).json() as CurrentUser;
    } catch (error) {
      if (error instanceof AuthApiError && error.status === 401) return null;
      throw error;
    }
  },
  login: async (phone: string, password: string) =>
    (await post('/login', { phone, password })).json() as Promise<CurrentUser>,
  logout: async () => { await post('/logout'); },
  changePassword: async (currentPassword: string, newPassword: string) =>
    (await post('/password', { currentPassword, newPassword })).json() as Promise<CurrentUser>,
  requestPasswordReset: async (phone: string) => { await post('/password-reset', { phone }); },
  confirmPasswordReset: async (token: string, newPassword: string) => {
    await post('/password-reset/confirm', { token, newPassword });
  },
};
