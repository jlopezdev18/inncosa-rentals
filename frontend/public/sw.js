/* global self, caches */

// Bump this version whenever a precached resource changes.
const CACHE_PREFIX = 'inncosa-pwa-';
const CACHE_NAME = `${CACHE_PREFIX}v2`;
const OFFLINE_URL = '/offline.html';
const PUBLIC_RESOURCES = [
  OFFLINE_URL,
  '/brand/inncosa-logo.png',
  '/manifest.webmanifest',
  '/icons/icon-192.png',
  '/icons/icon-512.png',
  '/icons/icon-maskable-512.png',
  '/icons/apple-touch-icon.png',
];

self.addEventListener('install', (event) => {
  event.waitUntil(caches.open(CACHE_NAME).then((cache) =>
    cache.addAll(PUBLIC_RESOURCES.map((url) => new Request(url, { cache: 'reload' })))));
});

self.addEventListener('activate', (event) => {
  event.waitUntil((async () => {
    const names = await caches.keys();
    await Promise.all(names.filter((name) => name.startsWith(CACHE_PREFIX) && name !== CACHE_NAME)
      .map((name) => caches.delete(name)));
    await self.clients.claim();
  })());
});

self.addEventListener('fetch', (event) => {
  const request = event.request;
  const url = new URL(request.url);

  // Never intercept API, writes, RSC payloads, private assets or another origin.
  if (request.method !== 'GET' || url.origin !== self.location.origin ||
      url.pathname === '/api' || url.pathname.startsWith('/api/') ||
      request.headers.has('RSC') || url.searchParams.has('_rsc')) return;

  if (PUBLIC_RESOURCES.includes(url.pathname) && !url.search) {
    event.respondWith((async () => {
      const cache = await caches.open(CACHE_NAME);
      const cached = await cache.match(request);
      if (cached) return cached;
      const response = await fetch(request);
      if (response.ok && response.type === 'basic') await cache.put(request, response.clone());
      return response;
    })());
    return;
  }

  if (request.mode === 'navigate') {
    event.respondWith((async () => {
      try {
        return await fetch(request);
      } catch {
        const cache = await caches.open(CACHE_NAME);
        return (await cache.match(OFFLINE_URL)) ?? Response.error();
      }
    })());
  }
});

// Push notifications. The backend sends { title, body, url, tag } (see PushMessage.java).
const NOTIFICATION_ICON = '/icons/icon-192.png';
const SUBSCRIPTION_URL = '/api/v1/notifications/push/subscription';

/** Only a path inside this app may be opened from a notification. */
function appPath(value) {
  return typeof value === 'string' && value.startsWith('/') && !value.startsWith('//') && !value.includes('\\')
    ? value : '/';
}

const text = (value) => (typeof value === 'string' ? value : '');

self.addEventListener('push', (event) => {
  let data = {};
  try {
    data = event.data ? event.data.json() : {};
  } catch {
    data = {};
  }
  const options = {
    body: text(data?.body),
    icon: NOTIFICATION_ICON,
    badge: NOTIFICATION_ICON,
    lang: 'es',
    data: { url: appPath(data?.url) },
  };
  if (text(data?.tag)) options.tag = data.tag;
  // Browsers require every push to show a notification, so one always appears.
  event.waitUntil(self.registration.showNotification(text(data?.title) || 'Inncosa Rentas', options));
});

self.addEventListener('notificationclick', (event) => {
  event.notification.close();
  const target = new URL(appPath(event.notification.data?.url), self.location.origin).href;
  event.waitUntil((async () => {
    const windows = await self.clients.matchAll({ type: 'window', includeUncontrolled: true });
    const open = windows.filter((client) => new URL(client.url).origin === self.location.origin);
    const exact = open.find((client) => client.url === target);
    if (exact) return exact.focus();
    for (const client of open) {
      try {
        const navigated = await client.navigate(target);
        if (navigated) return navigated.focus();
      } catch {
        // Not controlled by this worker yet; try the next window or open a new one.
      }
    }
    return self.clients.openWindow(target);
  })());
});

// The browser replaced the subscription (expired or rotated keys): subscribe again with the same server
// key and tell the backend. The session cookie goes along because the request is same-origin.
self.addEventListener('pushsubscriptionchange', (event) => {
  event.waitUntil((async () => {
    const applicationServerKey = event.oldSubscription?.options?.applicationServerKey;
    if (!applicationServerKey) return;
    const subscription = event.newSubscription
      ?? await self.registration.pushManager.subscribe({ userVisibleOnly: true, applicationServerKey });
    await fetch(SUBSCRIPTION_URL, {
      method: 'PUT',
      credentials: 'same-origin',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(subscription.toJSON()),
    });
  })());
});
