'use client';

import { AppShell, Box, Burger, Button, Group, Stack, Text, Title } from '@mantine/core';
import { useDisclosure } from '@mantine/hooks';
import {
  IconCalendarWeek, IconCash, IconChartBar, IconDashboard, IconPlus, IconTools, IconTruckDelivery, IconUsers,
} from '@tabler/icons-react';
import Link from 'next/link';
import { usePathname } from 'next/navigation';

import styles from './operating-shell.module.css';

const navItems = [
  { label: 'Panel', icon: IconDashboard, href: '/' },
  { label: 'Máquinas', icon: IconTools, href: '/equipment' },
  { label: 'Clientes', icon: IconUsers, href: '/clients' },
  { label: 'Rentas', icon: IconTruckDelivery, href: '/rentals' },
  { label: 'Reportes', icon: IconChartBar, href: '/reports' },
  { label: 'Pagos', icon: IconCash, href: null },
  { label: 'Calendario', icon: IconCalendarWeek, href: '/calendar' },
];

export function OperatingShell({ children }: { children: React.ReactNode }) {
  const [opened, { toggle, close }] = useDisclosure();
  const pathname = usePathname();
  const inClients = pathname.startsWith('/clients');
  const inRentals = pathname.startsWith('/rentals');

  return (
    <AppShell
      header={{ height: 64 }}
      navbar={{ width: 260, breakpoint: 'sm', collapsed: { mobile: !opened } }}
      padding={{ base: 'md', sm: 'xl' }}
    >
      <AppShell.Header>
        <Group h="100%" px="md" justify="space-between" wrap="nowrap">
          <Group gap="sm" wrap="nowrap">
            <Burger opened={opened} onClick={toggle} hiddenFrom="sm" size="sm" aria-label="Abrir o cerrar menú" />
            <Box className={styles.brandMark}><IconTools size={22} stroke={1.8} /></Box>
            <Box>
              <Title order={4}>Inncosa Rentas</Title>
              <Text size="xs" c="dimmed">Control operativo</Text>
            </Box>
          </Group>
          <Button component={Link} href={inRentals ? '/rentals/new' : inClients ? '/clients/new' : '/equipment/new'} leftSection={<IconPlus size={18} />} visibleFrom="sm" onClick={close}>
            {inRentals ? 'Nueva renta' : inClients ? 'Nuevo cliente' : 'Nueva máquina'}
          </Button>
        </Group>
      </AppShell.Header>
      <AppShell.Navbar p="md">
        <Text size="xs" fw={700} c="dimmed" tt="uppercase" mb="md" px="sm">Operación</Text>
        <Stack gap="xs">
          {navItems.map((item) => {
            const active = item.href === '/' ? pathname === '/' : Boolean(item.href && pathname.startsWith(item.href));
            return item.href ? (
              <Button
                key={item.label}
                component={Link}
                href={item.href}
                className={styles.navButton}
                variant={active ? 'light' : 'subtle'}
                color={active ? 'blue' : 'gray'}
                leftSection={<item.icon size={18} />}
                aria-current={active ? 'page' : undefined}
                onClick={close}
              >{item.label}</Button>
            ) : (
              <Button key={item.label} className={styles.navButton} variant="subtle" color="gray" disabled leftSection={<item.icon size={18} />}>
                {item.label}
              </Button>
            );
          })}
        </Stack>
      </AppShell.Navbar>
      <AppShell.Main><Box className={styles.content}>{children}</Box></AppShell.Main>
    </AppShell>
  );
}
