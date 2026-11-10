import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import ts from 'typescript';

function moduleUrl(path, replacements = {}) {
  let source = readFileSync(new URL(path, import.meta.url), 'utf8');
  for (const [before, after] of Object.entries(replacements)) source = source.replace(before, after);
  const { outputText } = ts.transpileModule(source, { compilerOptions: { module: ts.ModuleKind.ESNext, target: ts.ScriptTarget.ES2022 } });
  return `data:text/javascript;base64,${Buffer.from(outputText).toString('base64')}`;
}

const policy = await import(moduleUrl('../features/photos/optimize-photo.ts'));
const typesUrl = moduleUrl('../features/photos/types.ts');
const { photosApi, PhotoApiError } = await import(moduleUrl('../features/photos/api.ts', { "'./types'": JSON.stringify(typesUrl) }));
const equipment = { kind: 'equipment', equipmentId: 'machine-1' };
const prepared = { blob: new Blob(['image-content'], { type: 'image/webp' }), requestId: 'request-1' };

function transport(t, responses) {
  const original = globalThis.fetch;
  const calls = [];
  globalThis.fetch = async (url, options) => {
    calls.push({ url, ...options });
    assert.ok(responses.length, 'No unexpected HTTP requests');
    const next = responses.shift();
    if (next instanceof Error) throw next;
    return next;
  };
  t.after(() => { globalThis.fetch = original; });
  return calls;
}

const json = (value, status = 200) => new Response(JSON.stringify(value), { status, headers: { 'Content-Type': 'application/json' } });
const authorized = { photoId: 'photo-1', url: 'http://storage.test/pending/photo-1?signature=private', method: 'PUT', headers: { 'Content-Type': 'image/webp' }, expiresAt: '2026-11-06T15:00:00Z', confirmed: false };

test('rejects empty, oversized and unsupported originals before decoding', () => {
  assert.throws(() => policy.validateOriginalPhoto({ type: 'image/webp', size: 0 }), /vacía/);
  assert.throws(() => policy.validateOriginalPhoto({ type: 'image/jpeg', size: 10 * 1024 * 1024 + 1 }), /10 MB/);
  assert.throws(() => policy.validateOriginalPhoto({ type: 'image/svg+xml', size: 100 }), /JPEG, PNG o WebP/);
  for (const type of ['image/jpeg', 'image/png', 'image/webp']) {
    assert.doesNotThrow(() => policy.validateOriginalPhoto({ type, size: 10 * 1024 * 1024 }));
  }
});

test('fits landscape and portrait into 1600 pixels without enlarging small images', () => {
  assert.deepEqual(policy.photoDimensions({ width: 4000, height: 3000 }), { width: 1600, height: 1200 });
  assert.deepEqual(policy.photoDimensions({ width: 3000, height: 4000 }), { width: 1200, height: 1600 });
  assert.deepEqual(policy.photoDimensions({ width: 320, height: 240 }), { width: 320, height: 240 });
  assert.throws(() => policy.photoDimensions({ width: 0, height: 20 }), /dimensiones/);
});

test('uploads binary directly with signed headers and confirms only after storage accepts it', async (t) => {
  const calls = transport(t, [json(authorized), new Response(null, { status: 200 }), json({ id: 'photo-1' })]);
  const saved = await photosApi.upload(equipment, prepared);
  assert.equal(saved.id, 'photo-1');
  assert.equal(calls[0].url, '/api/v1/equipment/machine-1/photos/uploads');
  assert.deepEqual(JSON.parse(calls[0].body), { requestId: 'request-1', contentType: 'image/webp', fileSize: 13 });
  assert.equal(calls[1].url, authorized.url);
  assert.equal(calls[1].body, prepared.blob);
  assert.deepEqual(calls[1].headers, authorized.headers);
  assert.equal(calls[1].credentials, 'omit');
  assert.equal(calls[1].referrerPolicy, 'no-referrer');
  assert.equal(calls[2].url, '/api/v1/photos/photo-1/confirm');
  assert.ok(calls.every((call) => call.cache === 'no-store'));
});

test('a retry of an already confirmed request never overwrites the stored file', async (t) => {
  const calls = transport(t, [json({ ...authorized, url: null, confirmed: true }), json({ id: 'photo-1' })]);
  await photosApi.upload(equipment, prepared);
  assert.equal(calls.length, 2);
  assert.equal(JSON.parse(calls[0].body).requestId, 'request-1');
  assert.equal(calls[1].url, '/api/v1/photos/photo-1/confirm');
});

test('a failed transfer cannot create confirmed metadata', async (t) => {
  const calls = transport(t, [json(authorized), new Response(null, { status: 403 })]);
  await assert.rejects(photosApi.upload(equipment, prepared), /almacenamiento no aceptó/);
  assert.equal(calls.length, 2);
});

test('rental evidence carries its type and exact rental-item context', async (t) => {
  const calls = transport(t, [json({ ...authorized, confirmed: true }), json({ id: 'photo-1' })]);
  await photosApi.upload({ kind: 'rentalItem', rentalId: 'rental-2', rentalItemId: 'item-3', photoType: 'RETURN' }, prepared);
  assert.equal(calls[0].url, '/api/v1/rentals/rental-2/items/item-3/photos/uploads');
  assert.equal(JSON.parse(calls[0].body).photoType, 'RETURN');
});

test('authorization and expiry failures are reported without contacting object storage', async (t) => {
  const calls = transport(t, [json({ message: 'La sesión de carga venció' }, 409)]);
  await assert.rejects(photosApi.upload(equipment, prepared), (error) => error instanceof PhotoApiError && error.status === 409 && /venció/.test(error.message));
  assert.equal(calls.length, 1);
});
