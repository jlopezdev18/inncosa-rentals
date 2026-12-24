# Layouts

Root layout loads Barlow + Barlow Condensed and wraps everything in AppProviders > AuthGate. AuthGate renders OperatingShell (white header with Inncosa logo + 'Rentas' wordmark and user menu; burgundy 232px left sidebar on desktop; 5-slot bottom nav with center 'Nueva renta' on phones; 'Más' bottom sheet). Admin-only 'Usuarios' nav item.

### `frontend/app/layout.tsx`

```tsx
import '@mantine/core/styles.css';
import '@mantine/dates/styles.css';
import '@mantine/dropzone/styles.css';
import '@mantine/notifications/styles.css';
import '@fullcalendar/react/skeleton.css';
import '@fullcalendar/react/themes/classic/theme.css';
import '@fullcalendar/react/themes/classic/palette.css';
import './globals.css';

import { ColorSchemeScript, mantineHtmlProps } from '@mantine/core';
import type { Metadata, Viewport } from 'next';
import { Barlow, Barlow_Condensed } from 'next/font/google';

import { AppProviders } from '@/components/app-providers/app-providers';
import { ServiceWorkerRegistration } from '@/components/pwa/service-worker-registration';
import { AuthGate } from '@/features/auth/auth-gate';
import { brandColor } from '@/theme';

const barlow = Barlow({
  subsets: ['latin'], weight: ['400', '500', '600', '700'], variable: '--font-barlow', display: 'swap',
});
const barlowCondensed = Barlow_Condensed({
  subsets: ['latin'], weight: ['600', '700'], variable: '--font-barlow-condensed', display: 'swap',
});

export const metadata: Metadata = {
  title: 'Inncosa Rentas',
  description: 'Control de rentas de máquinas y equipos de Ferretería Inncosa.',
  icons: {
    icon: '/icons/icon-192.png',
    apple: '/icons/apple-touch-icon.png',
  },
  appleWebApp: { capable: true, title: 'Inncosa Rentas', statusBarStyle: 'default' },
};

export const viewport: Viewport = { themeColor: brandColor, viewportFit: 'cover' };

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="es" {...mantineHtmlProps} className={`${barlow.variable} ${barlowCondensed.variable}`}>
      <head>
        <ColorSchemeScript defaultColorScheme="light" />
      </head>
      <body>
        <ServiceWorkerRegistration />
        <AppProviders><AuthGate>{children}</AuthGate></AppProviders>
      </body>
    </html>
  );
}


```

### `frontend/components/operating-shell/operating-shell.tsx`

```tsx
'use client';

import { AppShell, Avatar, Box, Divider, Drawer, Group, Menu, Stack, Text, Title, UnstyledButton } from '@mantine/core';
import { useDisclosure } from '@mantine/hooks';
import {
  IconCalendarWeek, IconChartBar, IconDots, IconHome, IconKey, IconLogout, IconPlus, IconTools, IconTruckDelivery,
  IconUserShield, IconUsers,
  type Icon,
} from '@tabler/icons-react';
import Link from 'next/link';
import Image from 'next/image';
import { usePathname } from 'next/navigation';

import { ConnectionNotice } from '@/components/pwa/connection-notice';
import { InstallControl } from '@/components/pwa/install-control';
import { useAuth, useCurrentUser } from '@/features/auth/auth-context';
import { roleLabels } from '@/features/auth/types';

import styles from './operating-shell.module.css';

type NavItem = { label: string; icon: Icon; href: string };

const navItems: NavItem[] = [
  { label: 'Hoy', icon: IconHome, href: '/' },
  { label: 'Rentas', icon: IconTruckDelivery, href: '/rentals' },
  { label: 'Calendario', icon: IconCalendarWeek, href: '/calendar' },
  { label: 'Máquinas', icon: IconTools, href: '/equipment' },
  { label: 'Clientes', icon: IconUsers, href: '/clients' },
  { label: 'Reportes', icon: IconChartBar, href: '/reports' },
];
/** Only admins manage users. */
const usersItem: NavItem = { label: 'Usuarios', icon: IconUserShield, href: '/users' };
const byHref = (href: string) => navItems.find((item) => item.href === href)!;
/** Bottom bar on phones: the two most used sections on each side of the new rental button. */
const bottomStart = [byHref('/'), byHref('/rentals')];
const bottomEnd = [byHref('/equipment')];
const baseMoreItems = [byHref('/calendar'), byHref('/clients'), byHref('/reports')];

function initials(name: string) {
  return name.split(/\s+/).filter(Boolean).slice(0, 2).map((part) => part[0]!.toUpperCase()).join('');
}

/** Signed-in user, with the password change and logout. In the header on every screen size. */
function UserMenu() {
  const user = useCurrentUser();
  const { logout } = useAuth();
  return (
    <Menu position="bottom-end" width={240} withinPortal>
      <Menu.Target>
        <UnstyledButton className={styles.userButton} aria-label={`Cuenta de ${user.name}`}>
          <Avatar color="inncosa" radius="xl" size={36}>{initials(user.name)}</Avatar>
          <Box visibleFrom="sm" className={styles.userText}>
            <Text size="sm" fw={600} lh={1.2} truncate>{user.name}</Text>
            <Text size="xs" c="dimmed" lh={1.2}>{roleLabels[user.role]}</Text>
          </Box>
        </UnstyledButton>
      </Menu.Target>
      <Menu.Dropdown>
        <Menu.Label>{user.name} · {user.phone}</Menu.Label>
        <Menu.Item component={Link} href="/change-password" leftSection={<IconKey size={16} />}>Cambiar contraseña</Menu.Item>
        <Menu.Divider />
        <Menu.Item leftSection={<IconLogout size={16} />} onClick={() => void logout()}>Cerrar sesión</Menu.Item>
      </Menu.Dropdown>
    </Menu>
  );
}

function isActive(pathname: string, href: string) {
  if (href === '/') return pathname === '/';
  if (href === '/rentals') return pathname.startsWith('/rentals') && pathname !== '/rentals/new';
  return pathname.startsWith(href);
}

export function OperatingShell({ children }: { children: React.ReactNode }) {
  const [moreOpened, { open: openMore, close: closeMore }] = useDisclosure();
  const pathname = usePathname();
  const { isAdmin, logout } = useAuth();
  const sideItems = isAdmin ? [...navItems, usersItem] : navItems;
  const moreItems = isAdmin ? [...baseMoreItems, usersItem] : baseMoreItems;
  const moreActive = moreItems.some((item) => isActive(pathname, item.href));

  const bottomLink = (item: NavItem) => {
    const active = isActive(pathname, item.href);
    return (
      <Link key={item.href} href={item.href} className={styles.bottomItem} aria-current={active ? 'page' : undefined}>
        <item.icon size={24} stroke={active ? 2.2 : 1.7} aria-hidden />
        <span>{item.label}</span>
      </Link>
    );
  };

  return (
    <AppShell
      header={{ height: { base: 56, sm: 64 } }}
      navbar={{ width: 232, breakpoint: 'sm', collapsed: { mobile: true } }}
      padding={{ base: 'md', sm: 'xl' }}
      className={styles.shell}
    >
      <AppShell.Header className={styles.header}>
        <Group h="100%" px={{ base: 'md', sm: 'lg' }} gap="sm" wrap="nowrap">
          <Link href="/" className={styles.brand} aria-label="Inncosa Rentas, ir a Hoy">
            <Image src="/brand/inncosa-logo.png" alt="" width={66} height={39} unoptimized className={styles.brandLogo} />
            <Title order={2} className={styles.brandName}>Rentas</Title>
          </Link>
          <Box ml="auto"><UserMenu /></Box>
        </Group>
      </AppShell.Header>

      <AppShell.Navbar p="sm" className={styles.navbar} aria-label="Secciones">
        <Stack gap={4} component="nav">
          {sideItems.map((item) => {
            const active = isActive(pathname, item.href);
            return (
              <Link key={item.href} href={item.href} className={styles.navLink} aria-current={active ? 'page' : undefined}>
                <item.icon size={20} stroke={1.8} aria-hidden />
                <span>{item.label}</span>
              </Link>
            );
          })}
        </Stack>
        <Link href="/rentals/new" className={styles.navCta}>
          <IconPlus size={20} aria-hidden />
          Nueva renta
        </Link>
        <Box mt="auto" pt="xl"><InstallControl onBrand /></Box>
      </AppShell.Navbar>

      <AppShell.Main className={styles.main}>
        <Box className={styles.content}><ConnectionNotice />{children}</Box>
      </AppShell.Main>

      <nav className={styles.bottomNav} aria-label="Secciones">
        {bottomStart.map(bottomLink)}
        <Link href="/rentals/new" className={styles.bottomCta} aria-current={pathname === '/rentals/new' ? 'page' : undefined}>
          <span className={styles.bottomCtaIcon}><IconPlus size={26} stroke={2.4} aria-hidden /></span>
          <span>Nueva renta</span>
        </Link>
        {bottomEnd.map(bottomLink)}
        <UnstyledButton className={styles.bottomItem} onClick={openMore} aria-haspopup="dialog"
          aria-current={moreActive ? 'page' : undefined}>
          <IconDots size={24} stroke={moreActive ? 2.2 : 1.7} aria-hidden />
          <span>Más</span>
        </UnstyledButton>
      </nav>

      <Drawer opened={moreOpened} onClose={closeMore} position="bottom" title="Más secciones"
        classNames={{ content: styles.sheet }}>
        <Stack gap={4} component="nav" aria-label="Más secciones">
          {moreItems.map((item) => {
            const active = isActive(pathname, item.href);
            return (
              <Link key={item.href} href={item.href} onClick={closeMore} className={styles.sheetLink}
                aria-current={active ? 'page' : undefined}>
                <item.icon size={22} stroke={1.8} aria-hidden />
                <Text component="span" fw={600}>{item.label}</Text>
              </Link>
            );
          })}
        </Stack>
        <Divider my="sm" />
        <Stack gap={4}>
          <Link href="/change-password" onClick={closeMore} className={styles.sheetLink}
            aria-current={pathname === '/change-password' ? 'page' : undefined}>
            <IconKey size={22} stroke={1.8} aria-hidden />
            <Text component="span" fw={600}>Cambiar contraseña</Text>
          </Link>
          <UnstyledButton className={styles.sheetLink} onClick={() => { closeMore(); void logout(); }}>
            <IconLogout size={22} stroke={1.8} aria-hidden />
            <Text component="span" fw={600}>Cerrar sesión</Text>
          </UnstyledButton>
        </Stack>
        <Box mt="lg"><InstallControl /></Box>
      </Drawer>
    </AppShell>
  );
}

```

### `frontend/components/operating-shell/operating-shell.module.css`

```css
.header {
  background: #fff;
  border-bottom: 1px solid var(--app-hairline);
}

.brand {
  align-items: center;
  border-radius: var(--mantine-radius-sm);
  display: inline-flex;
  gap: 10px;
}

.brand:focus-visible {
  outline: 2px solid var(--mantine-color-inncosa-7);
  outline-offset: 4px;
}

.brandLogo {
  flex-shrink: 0;
  height: auto;
  object-fit: contain;
}

.brandName {
  border-left: 2px solid var(--mantine-color-inncosa-7);
  color: var(--mantine-color-inncosa-7);
  font-size: 1.375rem;
  line-height: 1;
  padding-left: 10px;
}

/* Desktop side navigation, in the brand burgundy. */
.navbar {
  background: var(--mantine-color-inncosa-7);
  border-inline-end: none;
  color: #fff;
  overflow-y: auto;
}

.navLink {
  align-items: center;
  border-radius: var(--mantine-radius-sm);
  color: rgba(255, 255, 255, 0.88);
  display: flex;
  font-weight: 500;
  gap: 12px;
  min-height: 44px;
  padding: 0 12px;
}

.navLink:hover {
  background: var(--mantine-color-inncosa-8);
  color: #fff;
}

.navLink[aria-current='page'] {
  background: #fff;
  color: var(--mantine-color-inncosa-8);
  font-weight: 700;
}

.navLink:focus-visible,
.navCta:focus-visible {
  outline: 2px solid #fff;
  outline-offset: 2px;
}

.navCta {
  align-items: center;
  border: 1.5px solid rgba(255, 255, 255, 0.7);
  border-radius: var(--mantine-radius-sm);
  color: #fff;
  display: flex;
  font-weight: 700;
  gap: 10px;
  justify-content: center;
  margin-top: var(--mantine-spacing-lg);
  min-height: 44px;
}

.navCta:hover {
  background: var(--mantine-color-inncosa-8);
}

.content {
  margin-inline: auto;
  max-width: 1280px;
  min-width: 0;
}

/* Phone bottom bar. Hidden from the sm breakpoint up, where the side navigation takes over. */
.bottomNav {
  display: none;
}

@media (max-width: 47.99em) {
  .shell .main {
    padding-bottom: calc(var(--bottom-nav-height) + var(--safe-bottom) + var(--mantine-spacing-xl));
  }

  .bottomNav {
    align-items: stretch;
    background: #fff;
    border-top: 1px solid var(--app-hairline);
    bottom: 0;
    display: grid;
    grid-template-columns: repeat(5, minmax(0, 1fr));
    height: calc(var(--bottom-nav-height) + var(--safe-bottom));
    left: 0;
    padding-bottom: var(--safe-bottom);
    position: fixed;
    right: 0;
    z-index: 150;
  }
}

.bottomItem,
.bottomCta {
  align-items: center;
  color: #5d6268;
  display: flex;
  flex-direction: column;
  font-size: 0.75rem;
  font-weight: 600;
  gap: 2px;
  justify-content: center;
  line-height: 1.1;
  min-width: 0;
  text-align: center;
}

.bottomItem[aria-current='page'] {
  color: var(--mantine-color-inncosa-7);
}

.bottomItem:focus-visible,
.bottomCta:focus-visible {
  outline: 2px solid var(--mantine-color-inncosa-7);
  outline-offset: -4px;
}

.bottomCta {
  color: var(--mantine-color-inncosa-7);
}

.bottomCtaIcon {
  align-items: center;
  background: var(--mantine-color-inncosa-7);
  border-radius: var(--mantine-radius-md);
  color: #fff;
  display: flex;
  height: 34px;
  justify-content: center;
  width: 46px;
}

/* The sheet is only as tall as its links. */
.sheet {
  border-radius: var(--mantine-radius-lg) var(--mantine-radius-lg) 0 0;
  flex: 0 0 auto;
  height: auto;
  max-height: 85dvh;
  width: 100%;
  padding-bottom: var(--safe-bottom);
}

.sheetLink {
  align-items: center;
  border-radius: var(--mantine-radius-sm);
  display: flex;
  gap: 14px;
  min-height: 52px;
  padding: 0 12px;
}

.sheetLink:hover {
  background: var(--mantine-color-gray-0);
}

.sheetLink[aria-current='page'] {
  background: var(--mantine-color-inncosa-0);
  color: var(--mantine-color-inncosa-8);
}

.userButton {
  align-items: center;
  border-radius: var(--mantine-radius-xl);
  display: flex;
  gap: 10px;
  max-width: 240px;
  min-height: 44px;
  padding: 4px;
}

.userButton:hover {
  background: var(--mantine-color-gray-0);
}

.userButton:focus-visible {
  outline: 2px solid var(--mantine-color-inncosa-7);
  outline-offset: 2px;
}

.userText {
  min-width: 0;
  padding-right: 8px;
}

.sheetLink:is(button) {
  width: 100%;
}

```

### `frontend/features/auth/auth-gate.tsx`

```tsx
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

```

### `frontend/components/app-providers/app-providers.tsx`

```tsx
'use client';

import { MantineProvider } from '@mantine/core';
import { Notifications } from '@mantine/notifications';
import { MutationCache, QueryCache, QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { useState } from 'react';

import { AuthProvider, authKeys } from '@/features/auth/auth-context';
import { theme } from '@/theme';

type AppProvidersProps = {
  children: React.ReactNode;
};

/** Every feature's API error carries the HTTP status. A 401 means the session ended (expired, logged out elsewhere, deactivated). */
function isSessionEnded(error: unknown) {
  return typeof error === 'object' && error !== null && 'status' in error && error.status === 401;
}

export function AppProviders({ children }: AppProvidersProps) {
  const [queryClient] = useState(() => {
    const onError = (error: unknown) => {
      // Clearing the user sends AuthGate back to the login screen.
      if (isSessionEnded(error) && client.getQueryData(authKeys.me)) client.setQueryData(authKeys.me, null);
    };
    const client: QueryClient = new QueryClient({
      queryCache: new QueryCache({ onError }),
      mutationCache: new MutationCache({ onError }),
      defaultOptions: {
        queries: {
          retry: (failureCount, error) => !isSessionEnded(error) && failureCount < 1,
          staleTime: 30_000,
        },
      },
    });
    return client;
  });

  return (
    <QueryClientProvider client={queryClient}>
      <MantineProvider theme={theme} defaultColorScheme="light">
        <Notifications position="top-right" />
        <AuthProvider>{children}</AuthProvider>
      </MantineProvider>
    </QueryClientProvider>
  );
}

```
