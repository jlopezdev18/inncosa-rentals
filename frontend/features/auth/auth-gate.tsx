'use client';

import { Alert, Button, Center, Loader, Stack, Text } from '@mantine/core';
import { IconAlertCircle, IconWifiOff } from '@tabler/icons-react';
import { usePathname, useRouter } from 'next/navigation';
import { useEffect } from 'react';

import { OperatingShell } from '@/components/operating-shell/operating-shell';

import { AuthApiError } from './api';
import { useAuth } from './auth-context';
import { AuthLayout } from './auth-layout';

/** Screens reachable without a session. */
const publicPaths = ['/login', '/forgot-password', '/reset-password'];
const changePasswordPath = '/change-password';
/** An emailed reset link must work even on a device that is already signed in. */
const resetPasswordPath = '/reset-password';

export function isPublicPath(pathname: string) {
  return publicPaths.some((path) => pathname === path || pathname.startsWith(`${path}/`));
}

/** Only same-site paths, so a crafted link cannot send the user elsewhere after login. */
export function safeNextPath(value: string | null) {
  if (!value || !value.startsWith('/') || value.startsWith('//') || value.startsWith('/\\')) return '/';
  return isPublicPath(value.split('?')[0]) ? '/' : value;
}

/**
 * Decides what the current route may show: public screens without the app shell, everything else
 * only with a session, and only the password change while the password is still temporary.
 */
export function AuthGate({ children }: { children: React.ReactNode }) {
  const { user, error, retry } = useAuth();
  const pathname = usePathname();
  const router = useRouter();
  const publicRoute = isPublicPath(pathname);
  const mustChange = Boolean(user?.mustChangePassword);
  const resetRoute = pathname === resetPasswordPath;

  const redirect = user === undefined ? null
    : user === null ? (publicRoute ? null : `/login${pathname === '/' ? '' : `?next=${encodeURIComponent(currentPath())}`}`)
      : resetRoute ? null
        : mustChange ? (pathname === changePasswordPath ? null : changePasswordPath)
          : publicRoute ? '/' : null;

  useEffect(() => {
    if (redirect) router.replace(redirect);
  }, [redirect, router]);

  if ((publicRoute && user === null) || (resetRoute && user)) return <>{children}</>;

  if (user === undefined && error) {
    // Status 0 means the request never reached the API; anything else is the API answering with an error.
    const offline = error instanceof AuthApiError && error.status === 0;
    return (
      <AuthLayout>
        <Alert color="red" icon={offline ? <IconWifiOff size={18} /> : <IconAlertCircle size={18} />}
          title={offline ? 'Sin conexión con el servidor' : 'No pudimos verificar tu sesión'} role="alert">
          <Stack gap="sm">
            <Text size="sm">
              {offline ? error.message : 'El servidor respondió con un error. Si acabas de actualizar la app, reinicia el backend.'}
            </Text>
            <Button variant="light" color="red" size="xs" onClick={retry}>Reintentar</Button>
          </Stack>
        </Alert>
      </AuthLayout>
    );
  }

  if (!user || redirect) {
    return <Center mih="100dvh"><Loader aria-label="Cargando" /></Center>;
  }

  // A temporary password grants nothing else, so its screen goes without navigation.
  if (mustChange) return <>{children}</>;

  return <OperatingShell>{children}</OperatingShell>;
}

function currentPath() {
  return typeof window === 'undefined' ? '/' : `${window.location.pathname}${window.location.search}`;
}
