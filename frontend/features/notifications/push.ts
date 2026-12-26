import { pushApi } from './api';

/**
 * Browser side of push notifications. A subscription belongs to the browser, not to the signed-in user,
 * so this file remembers who turned it on and drops it when someone else signs in on the same device.
 */

export type PushSupport =
  | 'supported'
  /** iPhone or iPad in Safari: push only works once the app is added to the home screen (iOS 16.4+). */
  | 'needs-install'
  /** Push needs HTTPS (localhost also counts as secure). */
  | 'insecure'
  | 'unsupported';

const ownerKey = 'inncosa-push-owner';

type StandaloneNavigator = Navigator & { standalone?: boolean };

export function isIOS() {
  return /iPad|iPhone|iPod/.test(navigator.userAgent) ||
    (navigator.platform === 'MacIntel' && navigator.maxTouchPoints > 1);
}

function isStandalone() {
  return window.matchMedia('(display-mode: standalone)').matches || (navigator as StandaloneNavigator).standalone === true;
}

export function pushSupport(): PushSupport {
  if (!window.isSecureContext) return 'insecure';
  const available = 'serviceWorker' in navigator && 'PushManager' in window && 'Notification' in window;
  if (available) return 'supported';
  return isIOS() && !isStandalone() ? 'needs-install' : 'unsupported';
}

/** base64url, as the backend sends the VAPID key, to the bytes PushManager.subscribe wants. */
export function base64UrlToBytes(value: string): Uint8Array<ArrayBuffer> {
  const base64 = value.replaceAll('-', '+').replaceAll('_', '/').padEnd(Math.ceil(value.length / 4) * 4, '=');
  const binary = atob(base64);
  const bytes = new Uint8Array(new ArrayBuffer(binary.length));
  for (let i = 0; i < binary.length; i++) bytes[i] = binary.codePointAt(i) ?? 0;
  return bytes;
}

function sameKey(subscription: PushSubscription, publicKey: string) {
  const current = subscription.options.applicationServerKey;
  if (!current) return false;
  const a = new Uint8Array(current);
  const b = base64UrlToBytes(publicKey);
  return a.length === b.length && a.every((byte, i) => byte === b[i]);
}

function withTimeout<T>(promise: Promise<T>, ms: number, message: string): Promise<T> {
  return Promise.race([promise, new Promise<T>((_, reject) => setTimeout(() => reject(new Error(message)), ms))]);
}

/**
 * The app's service worker. It is only registered on its own in production builds, so in development
 * it is registered here, the first time someone turns notifications on.
 */
async function registration(): Promise<ServiceWorkerRegistration> {
  const existing = await navigator.serviceWorker.getRegistration('/');
  if (!existing) await navigator.serviceWorker.register('/sw.js', { scope: '/', updateViaCache: 'none' });
  return withTimeout(navigator.serviceWorker.ready, 15_000, 'No pudimos preparar la app para recibir notificaciones.');
}

async function currentSubscription(): Promise<PushSubscription | null> {
  if (pushSupport() !== 'supported') return null;
  const existing = await navigator.serviceWorker.getRegistration('/');
  return existing ? existing.pushManager.getSubscription() : null;
}

export type PushState = {
  permission: NotificationPermission;
  /** This browser receives this user's notifications. */
  subscribed: boolean;
};

export async function pushState(userId: string, publicKey: string | null): Promise<PushState> {
  const permission = Notification.permission;
  const subscription = await currentSubscription();
  const subscribed = Boolean(subscription && publicKey && permission === 'granted'
    && sameKey(subscription, publicKey) && localStorage.getItem(ownerKey) === userId);
  return { permission, subscribed };
}

/** Asks for permission if needed and subscribes this browser for the user. Returns the permission. */
export async function enablePush(userId: string, publicKey: string): Promise<NotificationPermission> {
  const permission = Notification.permission === 'granted' ? 'granted' : await Notification.requestPermission();
  if (permission !== 'granted') return permission;
  const reg = await registration();
  let subscription = await reg.pushManager.getSubscription();
  if (subscription && !sameKey(subscription, publicKey)) {
    await subscription.unsubscribe();
    subscription = null;
  }
  subscription ??= await reg.pushManager.subscribe({ userVisibleOnly: true, applicationServerKey: base64UrlToBytes(publicKey) });
  await pushApi.subscribe(subscription.toJSON());
  localStorage.setItem(ownerKey, userId);
  return permission;
}

/** Stops this browser's notifications, on the server and in the browser. */
export async function disablePush(): Promise<void> {
  const subscription = await currentSubscription();
  localStorage.removeItem(ownerKey);
  if (!subscription) return;
  try {
    await pushApi.unsubscribe(subscription.endpoint);
  } finally {
    await subscription.unsubscribe();
  }
}

/** For logout: never blocks it for long and never fails it. */
export async function disablePushBeforeLogout(): Promise<void> {
  try {
    await withTimeout(disablePush(), 4_000, 'timeout');
  } catch {
    // The subscription stays on the server until the push service reports it gone.
  }
}

/**
 * Run once per signed-in user: keeps the server's copy of this browser's subscription current, renews
 * it if the server key changed, and drops it if another user had turned it on.
 */
export async function syncPush(userId: string, publicKey: string): Promise<void> {
  const subscription = await currentSubscription();
  if (!subscription) return;
  if (localStorage.getItem(ownerKey) !== userId) {
    // Someone else turned it on: their notifications must not reach this user. The server forgets the
    // old subscription the next time the push service reports it gone.
    localStorage.removeItem(ownerKey);
    await subscription.unsubscribe();
    return;
  }
  if (Notification.permission !== 'granted') {
    // Permission was revoked in the browser settings.
    await disablePush();
    return;
  }
  if (!sameKey(subscription, publicKey)) {
    await subscription.unsubscribe();
    await enablePush(userId, publicKey);
    return;
  }
  await pushApi.subscribe(subscription.toJSON());
}
