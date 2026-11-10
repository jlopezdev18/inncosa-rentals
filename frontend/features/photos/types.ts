export type PhotoType = 'EQUIPMENT' | 'DELIVERY' | 'RETURN';

export type Photo = {
  id: string;
  photoType: PhotoType;
  equipmentId: string;
  rentalId: string | null;
  rentalItemId: string | null;
  contentType: string;
  fileSize: number;
  createdAt: string;
  createdBy: string;
};

export type PhotoTarget =
  | { kind: 'equipment'; equipmentId: string }
  | { kind: 'rentalItem'; rentalId: string; rentalItemId: string; photoType: 'DELIVERY' | 'RETURN' };

export type PreparedPhoto = {
  blob: Blob;
  requestId: string;
};

export type UploadAuthorization = {
  photoId: string;
  url: string | null;
  method: 'PUT';
  headers: Record<string, string>;
  expiresAt: string;
  confirmed: boolean;
};

export type PhotoReadUrl = { url: string; expiresAt: string };

export function photoCollectionUrl(target: PhotoTarget) {
  if (target.kind === 'equipment') {
    return `/api/v1/equipment/${encodeURIComponent(target.equipmentId)}/photos`;
  }
  return `/api/v1/rentals/${encodeURIComponent(target.rentalId)}/items/${encodeURIComponent(target.rentalItemId)}/photos`;
}
