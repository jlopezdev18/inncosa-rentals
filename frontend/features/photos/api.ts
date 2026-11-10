import { photoCollectionUrl, type Photo, type PhotoReadUrl, type PhotoTarget, type PreparedPhoto, type UploadAuthorization } from './types';

export class PhotoApiError extends Error {
  constructor(message: string, public readonly status: number) {
    super(message);
    this.name = 'PhotoApiError';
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
        ? AbortSignal.any([options.signal, AbortSignal.timeout(30_000)])
        : AbortSignal.timeout(30_000),
    });
  } catch (error) {
    if (options.signal?.aborted) throw error;
    throw new PhotoApiError('No pudimos conectar para guardar la fotografía. Intenta de nuevo.', 0);
  }
  if (!response.ok) {
    const body: unknown = await response.json().catch(() => null);
    const message = body && typeof body === 'object' && 'message' in body && typeof body.message === 'string'
      ? body.message : 'No pudimos completar la operación de fotografías.';
    throw new PhotoApiError(response.status === 401 || response.status === 403
      ? 'No tienes permiso para acceder a las fotografías.' : message, response.status);
  }
  return response.json() as Promise<T>;
}

async function transferFile(authorization: UploadAuthorization, blob: Blob) {
  if (!authorization.url) throw new PhotoApiError('No recibimos autorización para subir la fotografía.', 0);
  let response: Response;
  try {
    response = await fetch(authorization.url, {
      method: authorization.method,
      headers: authorization.headers,
      body: blob,
      cache: 'no-store',
      credentials: 'omit',
      referrerPolicy: 'no-referrer',
      signal: AbortSignal.timeout(90_000),
    });
  } catch {
    throw new PhotoApiError('La subida se interrumpió. Reintenta para confirmar la fotografía.', 0);
  }
  if (!response.ok) throw new PhotoApiError('El almacenamiento no aceptó la fotografía. Reintenta la subida.', response.status);
}

export const photosApi = {
  list: (target: PhotoTarget, signal?: AbortSignal) =>
    request<Photo[]>(photoCollectionUrl(target), { signal }),
  readUrl: (id: string, signal?: AbortSignal) =>
    request<PhotoReadUrl>(`/api/v1/photos/${encodeURIComponent(id)}/read-url`, { signal }),
  async upload(target: PhotoTarget, photo: PreparedPhoto): Promise<Photo> {
    const authorization = await request<UploadAuthorization>(`${photoCollectionUrl(target)}/uploads`, {
      method: 'POST',
      body: JSON.stringify({
        requestId: photo.requestId,
        contentType: photo.blob.type,
        fileSize: photo.blob.size,
        ...(target.kind === 'rentalItem' ? { photoType: target.photoType } : {}),
      }),
    });
    if (!authorization.confirmed) await transferFile(authorization, photo.blob);
    return request<Photo>(`/api/v1/photos/${encodeURIComponent(authorization.photoId)}/confirm`, { method: 'POST' });
  },
};
