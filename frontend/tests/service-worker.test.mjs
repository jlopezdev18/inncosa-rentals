import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { runInNewContext } from 'node:vm';

const workerSource = readFileSync(new URL('../public/sw.js', import.meta.url), 'utf8');
const origin = 'https://inncosa.example';
const publicPaths = [
  '/offline.html', '/brand/inncosa-logo.png', '/manifest.webmanifest',
  '/icons/icon-192.png', '/icons/icon-512.png', '/icons/icon-maskable-512.png',
  '/icons/apple-touch-icon.png',
];

function harness(fetchImpl = async () => new Response('online')) {
  const handlers = new Map();
  const stored = new Map();
  const fetchCalls = [];
  const deleted = [];
  let claimed = false;
  let cacheNames = [];
  let installError;
  const cache = {
    async addAll(requests) {
      if (installError) throw installError;
      for (const request of requests) stored.set(new URL(request.url).pathname, new Response('public'));
    },
    async match(request) {
      const path = typeof request === 'string' ? request : new URL(request.url).pathname;
      return stored.get(path)?.clone();
    },
    async put(request, response) { stored.set(new URL(request.url).pathname, response); },
  };
  // Resolve root-relative precache URLs as a browser does.
  class WorkerRequest extends Request {
    constructor(url, options) { super(new URL(url, origin), options); }
  }
  const shown = [];
  const opened = [];
  const windows = [];
  runInNewContext(workerSource, {
    self: {
      location: { origin },
      registration: { async showNotification(title, options) { shown.push({ title, options }); } },
      clients: {
        async claim() { claimed = true; },
        async matchAll() { return windows; },
        async openWindow(url) { opened.push(url); return null; },
      },
      addEventListener(name, handler) { handlers.set(name, handler); },
    },
    caches: {
      async open() { return cache; },
      async keys() { return cacheNames; },
      async delete(name) { deleted.push(name); return true; },
    },
    Request: WorkerRequest, Response, URL,
    async fetch(request) { fetchCalls.push(request); return fetchImpl(request); },
  });
  return {
    stored, fetchCalls, deleted, shown, opened, windows,
    /** Delivers a push whose payload is this text, or none when undefined. */
    async push(payload) {
      let pending;
      const data = payload === undefined ? null : { json: () => JSON.parse(payload) };
      handlers.get('push')({ data, waitUntil(value) { pending = value; } });
      await pending;
    },
    async click(data) {
      let pending;
      let closed = false;
      handlers.get('notificationclick')({
        notification: { data, close() { closed = true; } },
        waitUntil(value) { pending = value; },
      });
      await pending;
      return closed;
    },
    get claimed() { return claimed; },
    set cacheNames(names) { cacheNames = names; },
    set installError(error) { installError = error; },
    async lifecycle(name) {
      let pending;
      handlers.get(name)({ waitUntil(value) { pending = value; } });
      await pending;
    },
    dispatch(path, { method = 'GET', mode = 'cors', headers } = {}) {
      const request = new Request(new URL(path, origin), { method, headers });
      Object.defineProperty(request, 'mode', { value: mode });
      let response;
      handlers.get('fetch')({ request, respondWith(value) { response = Promise.resolve(value); } });
      return response;
    },
  };
}

test('installation caches only the public assets needed offline', async () => {
  const worker = harness();
  await worker.lifecycle('install');
  assert.deepEqual([...worker.stored.keys()].sort(), [...publicPaths].sort());
});

test('failed precaching rejects installation instead of activating an incomplete worker', async () => {
  const worker = harness();
  worker.installError = new Error('asset unavailable');
  await assert.rejects(worker.lifecycle('install'), /asset unavailable/);
  assert.equal(worker.claimed, false);
});

test('public assets are available from cache without a network request', async () => {
  const worker = harness(async () => { throw new Error('offline'); });
  await worker.lifecycle('install');
  const response = await worker.dispatch('/icons/icon-192.png');
  assert.equal(await response.text(), 'public');
  assert.equal(worker.fetchCalls.length, 0);
});

test('online pages always reach the network and do not enter Cache Storage', async () => {
  const worker = harness();
  const response = await worker.dispatch('/rentals/123?tab=payments', { mode: 'navigate' });
  assert.equal(await response.text(), 'online');
  assert.equal(worker.fetchCalls.length, 1);
  assert.equal(worker.stored.size, 0);
});

test('failed deep navigation uses the cached offline document', async () => {
  const worker = harness(async () => { throw new Error('offline'); });
  worker.stored.set('/offline.html', new Response('<h1>Sin conexión</h1>', { headers: { 'Content-Type': 'text/html' } }));
  const response = await worker.dispatch('/equipment/123/calendar?date=2026-10-07', { mode: 'navigate' });
  assert.equal(response.headers.get('Content-Type'), 'text/html');
  assert.equal(await response.text(), '<h1>Sin conexión</h1>');
});

test('server errors remain server errors rather than becoming offline pages', async () => {
  for (const status of [401, 403, 404, 500, 503]) {
    const worker = harness(async () => new Response('server error', { status }));
    worker.stored.set('/offline.html', new Response('offline'));
    const response = await worker.dispatch('/rentals/123', { mode: 'navigate' });
    assert.equal(response.status, status);
    assert.equal(await response.text(), 'server error');
  }
});

test('API, writes, RSC, private assets and external requests are not intercepted', () => {
  const worker = harness();
  const requests = [
    ['/api/v1/equipment', {}],
    ['/api', { mode: 'navigate' }],
    ['/api/v1/rentals', { mode: 'navigate' }],
    ['/rentals', { method: 'POST' }],
    ['/rentals?_rsc=abc', {}],
    ['/rentals', { headers: { RSC: '1' } }],
    ['/private/photo.png', {}],
    ['/_next/static/chunk.js', {}],
    ['https://other.example/', { mode: 'navigate' }],
    ['/icons/icon-192.png?private=1', {}],
  ];
  for (const [path, options] of requests) assert.equal(worker.dispatch(path, options), undefined, path);
  assert.equal(worker.fetchCalls.length, 0);
  assert.equal(worker.stored.size, 0);
});

test('activation removes only old Inncosa caches and claims clients', async () => {
  const worker = harness();
  worker.cacheNames = ['inncosa-pwa-v1', 'inncosa-pwa-v2', 'another-app-v1'];
  await worker.lifecycle('activate');
  assert.deepEqual(worker.deleted, ['inncosa-pwa-v1']);
  assert.equal(worker.claimed, true);
});

test('a push shows the notification the backend sent', async () => {
  const worker = harness();
  await worker.push(JSON.stringify({ title: 'Devolución hoy', body: 'Constructora Díaz · EQ-1 Taladro', url: '/rentals/abc', tag: 'rental-abc-due' }));
  assert.equal(worker.shown.length, 1);
  assert.equal(worker.shown[0].title, 'Devolución hoy');
  assert.equal(worker.shown[0].options.body, 'Constructora Díaz · EQ-1 Taladro');
  assert.equal(worker.shown[0].options.tag, 'rental-abc-due');
  assert.equal(worker.shown[0].options.icon, '/icons/icon-192.png');
  assert.equal(worker.shown[0].options.data.url, '/rentals/abc');
});

test('a push without a readable payload still shows a notification', async () => {
  for (const payload of [undefined, 'not json', 'null', '{"title":5,"url":"https://evil.example"}']) {
    const worker = harness();
    await worker.push(payload);
    assert.equal(worker.shown.length, 1, String(payload));
    assert.equal(worker.shown[0].title, 'Inncosa Rentas');
    assert.equal(worker.shown[0].options.data.url, '/');
    assert.equal('tag' in worker.shown[0].options, false);
  }
});

test('tapping a notification opens its page inside the app only', async () => {
  const worker = harness();
  assert.equal(await worker.click({ url: '/rentals/abc' }), true);
  await worker.click({ url: '//evil.example/x' });
  await worker.click({ url: 'https://evil.example/' });
  await worker.click(undefined);
  assert.deepEqual(worker.opened, [`${origin}/rentals/abc`, `${origin}/`, `${origin}/`, `${origin}/`]);
});

test('tapping a notification reuses an open window of the app', async () => {
  const worker = harness();
  const focused = [];
  const navigated = [];
  const appWindow = {
    url: `${origin}/calendar`,
    async focus() { focused.push(this.url); return this; },
    async navigate(url) { navigated.push(url); return { url, focus: async () => { focused.push(url); } }; },
  };
  const otherSite = { url: 'https://other.example/', async focus() { throw new Error('not ours'); }, async navigate() { throw new Error('not ours'); } };
  worker.windows.push(otherSite, appWindow);
  await worker.click({ url: '/rentals/abc' });
  assert.deepEqual(navigated, [`${origin}/rentals/abc`]);
  assert.deepEqual(focused, [`${origin}/rentals/abc`]);
  assert.deepEqual(worker.opened, []);

  worker.windows.length = 0;
  worker.windows.push({ url: `${origin}/rentals/abc`, async focus() { focused.push('exact'); }, async navigate() { throw new Error('unused'); } });
  await worker.click({ url: '/rentals/abc' });
  assert.equal(focused.at(-1), 'exact');
});
