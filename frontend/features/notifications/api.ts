const pushUrl = '/api/v1/notifications/push';

export type PushConfig = {
  /** False while the server has no VAPID keys. */
  enabled: boolean;
  /** applicationServerKey for PushManager.subscribe, base64url. */
  publicKey: string | null;
};

export class PushApiError extends Error {
  constructor(message: string, public readonly status: number) {
    super(message);
    this.name = 'PushApiError';
  }
}

async function request(path: string, options: RequestInit = {}): Promise<Response> {
  let response: Response;
  try {
    response = await fetch(`${pushUrl}${path}`, {
      ...options,
      cache: 'no-store',
      credentials: 'same-origin',
      headers: { 'Content-Type': 'application/json', ...options.headers },
      signal: options.signal
        ? AbortSignal.any([options.signal, AbortSignal.timeout(15_000)])
        : AbortSignal.timeout(15_000),
    });
  } catch (error) {
    if (options.signal?.aborted) throw error;
    throw new PushApiError('No pudimos conectar con el servidor. Intenta de nuevo.', 0);
  }
  if (!response.ok) {
    const body: unknown = await response.json().catch(() => null);
    const message = body && typeof body === 'object' && 'message' in body && typeof body.message === 'string'
      ? body.message : null;
    throw new PushApiError(
      message && [400, 409].includes(response.status) ? message : 'No pudimos completar la operación. Intenta de nuevo.',
      response.status,
    );
  }
  return response;
}

export const pushApi = {
  config: async (signal?: AbortSignal) => (await request('/config', { signal })).json() as Promise<PushConfig>,
  /** Takes PushSubscription.toJSON(): { endpoint, keys: { p256dh, auth } }. */
  subscribe: async (subscription: PushSubscriptionJSON, signal?: AbortSignal) => {
    await request('/subscription', { method: 'PUT', body: JSON.stringify(subscription), signal });
  },
  unsubscribe: async (endpoint: string, signal?: AbortSignal) => {
    await request('/subscription', { method: 'DELETE', body: JSON.stringify({ endpoint }), signal });
  },
  sendTest: async () => (await request('/test', { method: 'POST' })).json() as Promise<{ delivered: number }>,
};
