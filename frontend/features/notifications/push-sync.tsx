'use client';

import { useEffect } from 'react';

import { useCurrentUser } from '@/features/auth/auth-context';

import { pushApi } from './api';
import { pushSupport, syncPush } from './push';

/** Renders nothing. Once per signed-in user, brings this browser's push subscription up to date. */
export function PushSync() {
  const { id } = useCurrentUser();
  useEffect(() => {
    if (pushSupport() !== 'supported' || Notification.permission === 'default') return;
    const controller = new AbortController();
    void (async () => {
      try {
        const config = await pushApi.config(controller.signal);
        if (config.enabled && config.publicKey && !controller.signal.aborted) await syncPush(id, config.publicKey);
      } catch {
        // Retried on the next visit; the notifications screen shows any real problem.
      }
    })();
    return () => controller.abort();
  }, [id]);
  return null;
}
