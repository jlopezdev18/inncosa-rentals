export const MAX_ORIGINAL_BYTES = 10 * 1024 * 1024;
export const MAX_PHOTO_BYTES = 2 * 1024 * 1024;
const TARGET_BYTES = 500 * 1024;
const MAX_DIMENSION = 1600;
const ACCEPTED_TYPES = ['image/jpeg', 'image/png', 'image/webp'];

export function validateOriginalPhoto(file: Pick<File, 'type' | 'size'>) {
  if (!ACCEPTED_TYPES.includes(file.type)) throw new Error('Selecciona una fotografía JPEG, PNG o WebP.');
  if (file.size === 0) throw new Error('La fotografía está vacía. Selecciona otro archivo.');
  if (file.size > MAX_ORIGINAL_BYTES) throw new Error('La fotografía original admite hasta 10 MB.');
}

export function photoDimensions(size: { width: number; height: number }) {
  if (size.width < 1 || size.height < 1) throw new Error('La fotografía no tiene dimensiones válidas.');
  const scale = Math.min(1, MAX_DIMENSION / Math.max(size.width, size.height));
  return { width: Math.max(1, Math.round(size.width * scale)), height: Math.max(1, Math.round(size.height * scale)) };
}

function encode(canvas: HTMLCanvasElement, format: string, quality: number): Promise<Blob> {
  return new Promise((resolve, reject) => canvas.toBlob(
    (blob) => blob ? resolve(blob) : reject(new Error('No pudimos preparar la fotografía. Selecciona otro archivo.')),
    format, quality,
  ));
}

async function compress(canvas: HTMLCanvasElement) {
  let blob = await encode(canvas, 'image/webp', 0.85);
  // Browsers may silently encode PNG when WebP is unavailable.
  const format = blob.type === 'image/webp' ? 'image/webp' : 'image/jpeg';
  if (blob.type !== format) blob = await encode(canvas, format, 0.85);
  for (const quality of [0.75, 0.65, 0.55]) {
    if (blob.size <= TARGET_BYTES) break;
    blob = await encode(canvas, format, quality);
  }
  if (blob.size > MAX_PHOTO_BYTES) throw new Error('La fotografía optimizada supera 2 MB. Selecciona una imagen más pequeña.');
  return blob;
}

function loadImage(file: File): Promise<HTMLImageElement> {
  return new Promise((resolve, reject) => {
    const url = URL.createObjectURL(file);
    const image = new Image();
    image.onload = () => { URL.revokeObjectURL(url); resolve(image); };
    image.onerror = () => { URL.revokeObjectURL(url); reject(new Error('No pudimos abrir la fotografía. Revisa que el archivo no esté dañado.')); };
    image.src = url;
  });
}

export async function optimizePhoto(file: File): Promise<Blob> {
  validateOriginalPhoto(file);
  const image = await loadImage(file);
  const size = photoDimensions({ width: image.naturalWidth, height: image.naturalHeight });
  const canvas = document.createElement('canvas');
  canvas.width = size.width;
  canvas.height = size.height;
  const context = canvas.getContext('2d');
  if (!context) throw new Error('Tu navegador no permite preparar fotografías. Intenta con otro navegador.');
  context.drawImage(image, 0, 0, size.width, size.height);
  return compress(canvas);
}
