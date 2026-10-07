import { copyFile, mkdir } from 'node:fs/promises';
import { extname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
import sharp from 'sharp';

const source = process.argv[2];
if (!source) throw new Error('Indica la ruta del archivo original: node scripts/pwa-icons.mjs <ruta>');

const publicDir = new URL('../public/', import.meta.url);
await mkdir(new URL('brand/', publicDir), { recursive: true });
await mkdir(new URL('icons/', publicDir), { recursive: true });

// Keep the original mark and proportions; only format, resize and add white padding.
const brandLogo = fileURLToPath(new URL('brand/inncosa-logo.png', publicDir));
if (extname(source).toLowerCase() === '.png') {
  if (resolve(source) !== resolve(brandLogo)) await copyFile(source, brandLogo);
}
else await sharp(source).rotate().png().toFile(brandLogo);

for (const [filename, size, ratio] of [
  ['icon-192.png', 192, 0.8],
  ['icon-512.png', 512, 0.8],
  // A square fitting within 56% stays inside the maskable safe circle (radius 40%).
  ['icon-maskable-512.png', 512, 0.56],
  ['apple-touch-icon.png', 180, 0.8],
]) {
  const inner = Math.floor(size * ratio);
  const logo = await sharp(source).rotate().resize(inner, inner, { fit: 'inside' }).flatten({ background: '#ffffff' }).png().toBuffer();
  await sharp({ create: { width: size, height: size, channels: 3, background: '#ffffff' } })
    .composite([{ input: logo, gravity: 'centre' }])
    .png()
    .toFile(fileURLToPath(new URL(`icons/${filename}`, publicDir)));
}

console.log('Logo original e iconos de instalación guardados en public/brand y public/icons.');
