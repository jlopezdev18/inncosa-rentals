'use client';

import {
  Alert, AppShell, Avatar, Box, Button, Divider, Drawer, Group, Menu, Stack, Text, Title, UnstyledButton,
} from '@mantine/core';
import { useDisclosure } from '@mantine/hooks';
import {
  IconBell, IconCalendarWeek, IconChartBar, IconLock, IconDots, IconHome, IconKey, IconLogout, IconPlus, IconTools, IconTruckDelivery,
  IconUserShield, IconUsers,
  type Icon,
} from '@tabler/icons-react';
import Link from 'next/link';
import Image from 'next/image';
import { usePathname } from 'next/navigation';

import { ConnectionNotice } from '@/components/pwa/connection-notice';
import { InstallControl } from '@/components/pwa/install-control';
import { accessFor, isAllowed } from '@/features/auth/access';
import { useAuth, useCurrentUser } from '@/features/auth/auth-context';
import { roleLabels } from '@/features/auth/types';
import { PushSync } from '@/features/notifications/push-sync';

import styles from './operating-shell.module.css';

type NavItem = { label: string; icon: Icon; href: string };

const navItems: NavItem[] = [
  { label: 'Hoy', icon: IconHome, href: '/' },
  { label: 'Rentas', icon: IconTruckDelivery, href: '/rentals' },
  { label: 'Calendario', icon: IconCalendarWeek, href: '/calendar' },
  { label: 'Máquinas', icon: IconTools, href: '/equipment' },
  { label: 'Clientes', icon: IconUsers, href: '/clients' },
  { label: 'Reportes', icon: IconChartBar, href: '/reports' },
  { label: 'Usuarios', icon: IconUserShield, href: '/users' },
];
/** Bottom bar on phones, in this order of preference: up to three sections around the new rental button. */
const bottomPreference = ['/', '/rentals', '/equipment', '/calendar', '/clients'];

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
        <Menu.Item component={Link} href="/notifications" leftSection={<IconBell size={16} />}>Notificaciones</Menu.Item>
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

/** Shown instead of a screen the user's permissions do not cover. */
function NoAccess() {
  return (
    <Alert color="gray" icon={<IconLock size={18} />} title="Sin acceso" maw={560} mx="auto" mt="xl">
      <Text size="sm" mb="sm">Tu usuario no tiene permiso para esta sección. Si lo necesitas, pídeselo a un administrador.</Text>
      <Button component={Link} href="/" size="xs" variant="default">Ir a Hoy</Button>
    </Alert>
  );
}

export function OperatingShell({ children }: { children: React.ReactNode }) {
  const [moreOpened, { open: openMore, close: closeMore }] = useDisclosure();
  const pathname = usePathname();
  const { can, canManageUsers, logout } = useAuth();
  const allowed = (href: string) => isAllowed(accessFor(href), can, canManageUsers);
  const canCreateRental = can('RENTALS_CREATE');
  const sideItems = navItems.filter((item) => allowed(item.href));
  const bottomItems = bottomPreference.filter(allowed).slice(0, 3)
    .map((href) => navItems.find((item) => item.href === href)!);
  const bottomStart = bottomItems.slice(0, 2);
  const bottomEnd = bottomItems.slice(2);
  const moreItems = sideItems.filter((item) => !bottomItems.includes(item));
  const moreActive = moreItems.some((item) => isActive(pathname, item.href));
  const bottomColumns = bottomItems.length + (canCreateRental ? 1 : 0) + 1;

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
        {canCreateRental ? (
          <Link href="/rentals/new" className={styles.navCta}>
            <IconPlus size={20} aria-hidden />
            Nueva renta
          </Link>
        ) : null}
        <Box mt="auto" pt="xl"><InstallControl onBrand /></Box>
      </AppShell.Navbar>

      <AppShell.Main className={styles.main}>
        <PushSync />
        <Box className={styles.content}>
          <ConnectionNotice />
          {allowed(pathname) ? children : <NoAccess />}
        </Box>
      </AppShell.Main>

      <nav className={styles.bottomNav} aria-label="Secciones"
        style={{ gridTemplateColumns: `repeat(${bottomColumns}, minmax(0, 1fr))` }}>
        {bottomStart.map(bottomLink)}
        {canCreateRental ? (
          <Link href="/rentals/new" className={styles.bottomCta} aria-current={pathname === '/rentals/new' ? 'page' : undefined}>
            <span className={styles.bottomCtaIcon}><IconPlus size={26} stroke={2.4} aria-hidden /></span>
            <span>Nueva renta</span>
          </Link>
        ) : null}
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
          <Link href="/notifications" onClick={closeMore} className={styles.sheetLink}
            aria-current={pathname === '/notifications' ? 'page' : undefined}>
            <IconBell size={22} stroke={1.8} aria-hidden />
            <Text component="span" fw={600}>Notificaciones</Text>
          </Link>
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
