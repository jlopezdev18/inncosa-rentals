'use client';

import {
  Alert, Avatar, Badge, Box, Button, Card, Chip, Group, Skeleton, Stack, Table, Text, TextInput, Title,
} from '@mantine/core';
import { IconAlertCircle, IconChevronRight, IconCrown, IconInfoCircle, IconLock, IconPlus, IconSearch } from '@tabler/icons-react';
import { useQueryClient } from '@tanstack/react-query';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { useState } from 'react';

import { useAuth } from '@/features/auth/auth-context';
import { roleLabels, type UserRole } from '@/features/auth/types';

import { permissionSummary } from './permissions';
import { userKeys, useUserList } from './queries';
import { TemporaryPasswordModal } from './temporary-password-modal';
import type { AppUser, UserWithTemporaryPassword } from './types';
import { UserFormModal } from './user-form';
import styles from './user-list.module.css';

const lastLogin = new Intl.DateTimeFormat('es-HN', { dateStyle: 'medium', timeStyle: 'short', timeZone: 'America/Tegucigalpa' });
const roleOrder: UserRole[] = ['SUPERADMIN', 'ADMIN', 'USER'];

export function initials(name: string) {
  return name.split(/\s+/).filter(Boolean).slice(0, 2).map((part) => part[0]!.toUpperCase()).join('');
}

export function RoleBadge({ role }: { role: UserRole }) {
  if (role === 'SUPERADMIN') {
    return <Badge variant="filled" color="inncosa" leftSection={<IconCrown size={12} />}>{roleLabels[role]}</Badge>;
  }
  return <Badge variant="light" color={role === 'ADMIN' ? 'inncosa' : 'gray'}>{roleLabels[role]}</Badge>;
}

export function StatusBadges({ user }: { user: AppUser }) {
  return (
    <>
      {!user.active ? <Badge variant="outline" color="gray">Inactivo</Badge> : null}
      {user.active && user.locked ? <Badge variant="light" color="red" leftSection={<IconLock size={12} />}>Bloqueado</Badge> : null}
      {user.active && user.mustChangePassword ? <Badge variant="light" color="yellow">Contraseña temporal</Badge> : null}
    </>
  );
}

function PermissionsText({ user }: { user: AppUser }) {
  if (user.role === 'SUPERADMIN') return <Text size="sm" c="dimmed">Todos los permisos</Text>;
  if (user.role === 'ADMIN') return <Text size="sm" c="dimmed">Todo menos anular pagos</Text>;
  return <Text size="sm">{permissionSummary(user.permissions)}</Text>;
}

export function UserList() {
  const { user: me, canManageUsers } = useAuth();
  const router = useRouter();
  const queryClient = useQueryClient();
  const query = useUserList();
  const [creating, setCreating] = useState(false);
  const [temporary, setTemporary] = useState<UserWithTemporaryPassword | null>(null);
  const [role, setRole] = useState<'ALL' | UserRole>('ALL');
  const [search, setSearch] = useState('');

  if (!canManageUsers) {
    return (
      <Alert color="red" icon={<IconAlertCircle size={18} />} title="Sin acceso" role="alert" maw={560} mx="auto">
        Solo un administrador puede gestionar usuarios.
      </Alert>
    );
  }

  const users = query.data ?? [];
  const term = search.trim().toLocaleLowerCase('es');
  const digits = term.replace(/\D/g, '');
  const visible = users.filter((user) => (role === 'ALL' || user.role === role)
    && (!term || user.name.toLocaleLowerCase('es').includes(term) || (digits && user.phone.replace(/\D/g, '').includes(digits))));
  const count = (value: UserRole) => users.filter((user) => user.role === value).length;
  const name = (user: AppUser) => `${user.name}${user.id === me?.id ? ' (tú)' : ''}`;
  const href = (user: AppUser) => `/users/${user.id}`;

  return (
    <Stack gap="lg">
      <Group justify="space-between" align="flex-end">
        <Box>
          <Title order={1} size="h2">Usuarios</Title>
          <Text c="dimmed">Quién entra a la app y qué puede hacer.</Text>
        </Box>
        <Button leftSection={<IconPlus size={18} />} onClick={() => setCreating(true)}>Nuevo usuario</Button>
      </Group>

      <Group justify="space-between" gap="sm">
        <Chip.Group value={role} onChange={(value) => setRole(value as typeof role)}>
          <Group gap={8} className={styles.chips} role="radiogroup" aria-label="Filtrar por rol">
            <Chip value="ALL" variant="filled">Todos {users.length}</Chip>
            {roleOrder.map((value) => (
              <Chip key={value} value={value} variant="filled">{roleLabels[value]} {count(value)}</Chip>
            ))}
          </Group>
        </Chip.Group>
        <TextInput aria-label="Buscar usuarios" type="search" placeholder="Buscar por nombre o celular"
          leftSection={<IconSearch size={18} />} value={search} onChange={(event) => setSearch(event.currentTarget.value)}
          className={styles.search} />
      </Group>

      {query.isError ? (
        <Alert color="red" title="No pudimos cargar los usuarios" icon={<IconAlertCircle size={18} />} role="alert">
          <Text size="sm" mb="sm">{query.error.message}</Text>
          <Button color="red" variant="light" size="xs" onClick={() => void query.refetch()}>Reintentar</Button>
        </Alert>
      ) : query.isPending ? (
        <Stack role="status" aria-label="Cargando usuarios"><Skeleton height={56} /><Skeleton height={56} /></Stack>
      ) : visible.length === 0 ? (
        <Card withBorder padding="lg"><Text c="dimmed" ta="center">Ningún usuario coincide con el filtro.</Text></Card>
      ) : (
        <>
          <Card withBorder padding={0} className={styles.desktopTable}>
            <Table verticalSpacing="sm" horizontalSpacing="md" highlightOnHover>
              <Table.Thead><Table.Tr>
                <Table.Th>Usuario</Table.Th><Table.Th>Celular</Table.Th><Table.Th>Rol y estado</Table.Th>
                <Table.Th>Permisos</Table.Th><Table.Th>Último ingreso</Table.Th><Table.Th aria-label="Abrir" />
              </Table.Tr></Table.Thead>
              <Table.Tbody>{visible.map((user) => (
                <Table.Tr key={user.id} className={styles.row} opacity={user.active ? 1 : 0.6}
                  onClick={() => router.push(href(user))}>
                  <Table.Td>
                    <Group gap="sm" wrap="nowrap">
                      <Avatar color="inncosa" variant={user.role === 'SUPERADMIN' ? 'filled' : 'light'} radius="xl">{initials(user.name)}</Avatar>
                      <Box miw={0}>
                        <Text fw={600} size="sm" className={styles.name}>{name(user)}</Text>
                        <Text size="xs" c="dimmed" className={styles.name}>{user.email ?? 'Sin correo'}</Text>
                      </Box>
                    </Group>
                  </Table.Td>
                  <Table.Td><Text size="sm">{user.phone}</Text></Table.Td>
                  <Table.Td><Group gap={6}><RoleBadge role={user.role} /><StatusBadges user={user} /></Group></Table.Td>
                  <Table.Td><PermissionsText user={user} /></Table.Td>
                  <Table.Td><Text size="sm">{user.lastLoginAt ? lastLogin.format(new Date(user.lastLoginAt)) : 'Nunca'}</Text></Table.Td>
                  <Table.Td>
                    <Link href={href(user)} className={styles.open} onClick={(event) => event.stopPropagation()}>
                      {user.role === 'USER' ? 'Permisos' : 'Ver'}<IconChevronRight size={16} aria-hidden />
                    </Link>
                  </Table.Td>
                </Table.Tr>
              ))}</Table.Tbody>
            </Table>
          </Card>

          <Stack gap="sm" className={styles.mobileList}>{visible.map((user) => (
            <Link key={user.id} href={href(user)} className={styles.card} data-inactive={!user.active || undefined}>
              <Avatar color="inncosa" variant={user.role === 'SUPERADMIN' ? 'filled' : 'light'} radius="xl">{initials(user.name)}</Avatar>
              <Stack gap={4} miw={0} style={{ flex: 1 }}>
                <Text fw={600} className={styles.name}>{name(user)}</Text>
                <Text size="sm">{user.phone}</Text>
                <Group gap={6}><RoleBadge role={user.role} /><StatusBadges user={user} /></Group>
                <PermissionsText user={user} />
              </Stack>
              <IconChevronRight size={20} className={styles.chevron} aria-hidden />
            </Link>
          ))}</Stack>
        </>
      )}

      <Alert color="inncosa" variant="light" icon={<IconInfoCircle size={18} />}>
        Los <strong>administradores</strong> crean usuarios y les dan permisos. Solo el <strong>superadministrador</strong>{' '}
        gestiona administradores y anula pagos.
      </Alert>

      {creating ? (
        <UserFormModal
          onClose={() => setCreating(false)}
          onCreated={(created) => { setCreating(false); void queryClient.invalidateQueries({ queryKey: userKeys.all }); setTemporary(created); }}
          onUpdated={() => setCreating(false)}
        />
      ) : null}

      {temporary ? (
        <TemporaryPasswordModal result={temporary} onClose={() => {
          const created = temporary.user;
          setTemporary(null);
          // A new user goes straight to their page to review the permissions.
          router.push(href(created));
        }} />
      ) : null}
    </Stack>
  );
}
