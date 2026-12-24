'use client';

import {
  Alert, Anchor, Avatar, Badge, Box, Button, Card, Group, Modal, SegmentedControl, Skeleton, Stack, Switch, Text, Title,
  UnstyledButton,
} from '@mantine/core';
import { notifications } from '@mantine/notifications';
import {
  IconAlertCircle, IconArrowLeft, IconCheck, IconCircleCheckFilled, IconEdit, IconInfoCircle, IconKey, IconLock,
  IconUserCheck, IconUserOff,
} from '@tabler/icons-react';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import Link from 'next/link';
import { useState } from 'react';

import { authKeys, useCurrentUser } from '@/features/auth/auth-context';
import { canManageRole, roleDescriptions, roleLabels, type Permission, type UserRole } from '@/features/auth/types';

import { usersApi } from './api';
import {
  allPermissions, grantablePermissions, matchingProfile, permissionModules, permissionProfiles, type PermissionProfile,
} from './permissions';
import { userKeys, useUser } from './queries';
import { TemporaryPasswordModal } from './temporary-password-modal';
import { toRequest, type AppUser, type UserWithTemporaryPassword } from './types';
import styles from './user-detail.module.css';
import { UserFormModal } from './user-form';
import { initials, RoleBadge, StatusBadges } from './user-list';

const roles: UserRole[] = ['SUPERADMIN', 'ADMIN', 'USER'];
const lastLogin = new Intl.DateTimeFormat('es-HN', { dateStyle: 'medium', timeStyle: 'short', timeZone: 'America/Tegucigalpa' });

type Confirmation = 'deactivate' | 'reset';

const sameSet = (a: readonly Permission[], b: readonly Permission[]) =>
  a.length === b.length && a.every((permission) => b.includes(permission));

export function UserDetail({ id }: Readonly<{ id: string }>) {
  const query = useUser(id);
  if (query.isPending) {
    return <Stack role="status" aria-label="Cargando usuario"><Skeleton height={40} width={200} /><Skeleton height={320} /></Stack>;
  }
  if (query.isError) {
    return (
      <Alert color="red" title="No pudimos cargar el usuario" icon={<IconAlertCircle size={18} />} role="alert" maw={560}>
        <Text size="sm" mb="sm">{query.error.message}</Text>
        <Group gap="xs">
          <Button color="red" variant="light" size="xs" onClick={() => void query.refetch()}>Reintentar</Button>
          <Button component={Link} href="/users" variant="default" size="xs">Volver a usuarios</Button>
        </Group>
      </Alert>
    );
  }
  // Keyed by the saved version so the editor restarts from what the server has after every save.
  return <UserEditor key={`${query.data.id}:${query.data.role}:${query.data.permissions.join(',')}`} user={query.data} />;
}

function UserEditor({ user }: Readonly<{ user: AppUser }>) {
  const me = useCurrentUser();
  const queryClient = useQueryClient();
  const self = user.id === me.id;
  const manageable = !self && canManageRole(me.role, user.role);
  const [role, setRole] = useState<UserRole>(user.role);
  const [permissions, setPermissions] = useState<Permission[]>(user.role === 'USER' ? user.permissions : []);
  const [pickedProfile, setPickedProfile] = useState<PermissionProfile | null>(null);
  const [editingData, setEditingData] = useState(false);
  const [confirming, setConfirming] = useState<Confirmation | null>(null);
  const [temporary, setTemporary] = useState<UserWithTemporaryPassword | null>(null);

  const refresh = async () => {
    await queryClient.invalidateQueries({ queryKey: userKeys.all });
    if (self) await queryClient.invalidateQueries({ queryKey: authKeys.me });
  };

  const savedPermissions = user.role === 'USER' ? user.permissions : [];
  const dirty = role !== user.role || (role === 'USER' && !sameSet(permissions, savedPermissions));
  const profile = matchingProfile(permissions);

  const save = useMutation({
    mutationFn: () => usersApi.update(user.id, { ...toRequest(user), role, permissions: role === 'USER' ? permissions : [] }),
    onSuccess: async (updated) => {
      await refresh();
      notifications.show({ title: 'Permisos guardados', message: `${updated.name} ya trabaja con los cambios.`, color: 'green',
        icon: <IconCheck size={18} /> });
    },
  });

  const action = useMutation({
    mutationFn: async (kind: Confirmation | 'activate') => {
      if (kind === 'reset') return { kind, reset: await usersApi.resetPassword(user.id) };
      return { kind, user: kind === 'activate' ? await usersApi.activate(user.id) : await usersApi.deactivate(user.id) };
    },
    onSuccess: async (result) => {
      setConfirming(null);
      await refresh();
      if (result.kind === 'reset') setTemporary(result.reset);
      else notifications.show({
        title: result.user.active ? 'Usuario activado' : 'Usuario desactivado',
        message: result.user.active ? `${result.user.name} ya puede iniciar sesión.` : `${result.user.name} ya no puede entrar.`,
        color: 'green', icon: <IconCheck size={18} />,
      });
    },
    onError: (error) => notifications.show({ title: 'No pudimos completar la acción', message: error.message, color: 'red' }),
  });

  const editable = manageable && role === 'USER';
  const shown = role === 'USER' ? permissions : allPermissions.filter((permission) => role === 'SUPERADMIN' || permission !== 'PAYMENTS_VOID');

  function toggle(permission: Permission, on: boolean) {
    setPermissions((current) => on ? [...current, permission] : current.filter((value) => value !== permission));
  }

  function pickProfile(next: PermissionProfile | null) {
    setPickedProfile(next);
    // "Personalizado" starts from nothing, so every permission is chosen by hand.
    setPermissions(next ? next.permissions : []);
  }

  function reset() {
    setRole(user.role);
    setPermissions(savedPermissions);
    setPickedProfile(null);
    save.reset();
  }

  return (
    <Stack gap="lg" pb={dirty ? 96 : undefined}>
      <Anchor component={Link} href="/users" fw={600} className={styles.back}>
        <IconArrowLeft size={18} aria-hidden /> Usuarios
      </Anchor>

      <Box className={styles.layout}>
        <Stack gap="md" className={styles.aside}>
          <Card withBorder padding="md">
            <Group align="flex-start" wrap="nowrap" gap="sm">
              <Avatar color="inncosa" variant={user.role === 'SUPERADMIN' ? 'filled' : 'light'} radius="xl" size={48}>
                {initials(user.name)}
              </Avatar>
              <Box miw={0} style={{ flex: 1 }}>
                <Title order={1} size="h3" className={styles.name}>{user.name}{self ? ' (tú)' : ''}</Title>
                <Text size="sm">{user.phone}</Text>
                {user.email ? <Text size="sm" c="dimmed" className={styles.name}>{user.email}</Text> : null}
                <Text size="xs" c="dimmed" mt={4}>
                  Último ingreso: {user.lastLoginAt ? lastLogin.format(new Date(user.lastLoginAt)) : 'nunca'}
                </Text>
                <Group gap={6} mt="xs"><RoleBadge role={user.role} /><StatusBadges user={user} /></Group>
              </Box>
            </Group>
            {manageable || self ? (
              <Group gap="xs" mt="md" grow>
                <Button variant="default" size="xs" leftSection={<IconEdit size={16} />} onClick={() => setEditingData(true)}>
                  Editar datos
                </Button>
                {manageable && user.active ? (
                  <Button variant="default" size="xs" leftSection={<IconKey size={16} />} onClick={() => setConfirming('reset')}>
                    Contraseña temporal
                  </Button>
                ) : null}
              </Group>
            ) : null}
            {manageable ? (
              user.active ? (
                <Button variant="subtle" color="red" size="xs" mt="xs" fullWidth leftSection={<IconUserOff size={16} />}
                  onClick={() => setConfirming('deactivate')}>
                  Desactivar usuario
                </Button>
              ) : (
                <Button variant="light" size="xs" mt="xs" fullWidth leftSection={<IconUserCheck size={16} />}
                  loading={action.isPending} onClick={() => action.mutate('activate')}>
                  Activar usuario
                </Button>
              )
            ) : null}
          </Card>

          {!manageable ? (
            <Alert color="gray" icon={<IconLock size={18} />}>
              {self ? 'No puedes cambiar tu propio rol ni tus permisos.' : 'Solo el superadministrador gestiona administradores.'}
            </Alert>
          ) : null}

          <Card withBorder padding="md">
            <Title order={2} size="h4" mb="sm">Rol</Title>
            <SegmentedControl fullWidth value={role} disabled={!manageable} onChange={(value) => setRole(value as UserRole)}
              data={roles.map((value) => ({
                value, disabled: !canManageRole(me.role, value),
                label: canManageRole(me.role, value) || !manageable ? roleLabels[value]
                  : <Group gap={4} justify="center" wrap="nowrap"><IconLock size={14} aria-hidden />{roleLabels[value]}</Group>,
              }))} />
            <Text size="xs" c="dimmed" mt="xs">
              {roleDescriptions[role]}
              {manageable && me.role !== 'SUPERADMIN' ? ' Solo el superadministrador crea administradores.' : ''}
            </Text>
          </Card>

          {editable ? (
            <Card withBorder padding="md">
              <Title order={2} size="h4">Perfil rápido</Title>
              <Text size="xs" c="dimmed" mb="sm">Los perfiles solo rellenan los permisos; puedes cambiar cualquiera.</Text>
              <Box className={styles.profiles}>
                {[...permissionProfiles, null].map((option) => {
                  const selected = option ? profile?.key === option.key : profile === null;
                  return (
                    <UnstyledButton key={option?.key ?? 'custom'} className={styles.profile} data-selected={selected || undefined}
                      aria-pressed={selected} onClick={() => pickProfile(option)}>
                      <Box style={{ flex: 1 }} miw={0}>
                        <Text size="sm" fw={600}>{option?.label ?? 'Personalizado'}</Text>
                        <Text size="xs" c="dimmed">{option?.description ?? 'Empieza sin permisos y elige cada uno'}</Text>
                      </Box>
                      {selected ? <IconCircleCheckFilled size={20} className={styles.check} aria-hidden />
                        : <span className={styles.radio} aria-hidden />}
                    </UnstyledButton>
                  );
                })}
              </Box>
            </Card>
          ) : null}
        </Stack>

        <Stack gap="md" miw={0}>
          <Group gap="sm" wrap="nowrap">
            <Title order={2} size="h3">Permisos</Title>
            <Badge variant="light" color="gray" size="lg" className={styles.count}>{shown.length} de {allPermissions.length}</Badge>
            {editable ? (
              <Group gap="md" ml="auto" wrap="nowrap">
                <Anchor component="button" size="sm" fw={600} onClick={() => { setPickedProfile(null); setPermissions(grantablePermissions); }}>
                  Activar todo
                </Anchor>
                <Anchor component="button" size="sm" fw={600} c="dimmed" onClick={() => { setPickedProfile(null); setPermissions([]); }}>
                  Quitar todo
                </Anchor>
              </Group>
            ) : null}
          </Group>

          {role !== 'USER' ? (
            <Alert color="inncosa" variant="light" icon={<IconInfoCircle size={18} />}>
              {role === 'SUPERADMIN' ? 'El superadministrador tiene todos los permisos.' : 'Un administrador tiene todos los permisos menos anular pagos.'}
            </Alert>
          ) : pickedProfile && profile?.key !== pickedProfile.key ? (
            <Alert color="yellow" variant="light" icon={<IconInfoCircle size={18} />}>
              Cambiaste permisos del perfil {pickedProfile.label}; ahora es Personalizado.
            </Alert>
          ) : null}

          <Box className={styles.modules}>
            {permissionModules.map((module) => {
              const on = module.items.filter((item) => shown.includes(item.permission)).length;
              return (
                <Card key={module.key} withBorder padding={0} className={styles.module}>
                  <Group gap="sm" px="md" py="sm" wrap="nowrap">
                    <span className={styles.moduleIcon}><module.icon size={18} aria-hidden /></span>
                    <Title order={3} size="h4">{module.label}</Title>
                    <Text size="xs" fw={600} c="dimmed" ml="auto">{on} de {module.items.length}</Text>
                  </Group>
                  {module.items.map((item) => {
                    const locked = item.superadminOnly && role !== 'SUPERADMIN';
                    return (
                      <Group key={item.permission} className={styles.permission} wrap="nowrap" gap="md">
                        <Box style={{ flex: 1 }} miw={0}>
                          <Group gap={6}>
                            <Text size="sm" fw={600} c={locked ? 'dimmed' : undefined}>{item.label}</Text>
                            {item.superadminOnly ? (
                              <Badge size="sm" variant="light" color="red" leftSection={<IconLock size={11} />}>Solo superadmin</Badge>
                            ) : null}
                          </Group>
                          <Text size="xs" c="dimmed">{item.description}</Text>
                        </Box>
                        <Switch checked={shown.includes(item.permission)} disabled={!editable || locked} size="md"
                          aria-label={item.label} onChange={(event) => toggle(item.permission, event.currentTarget.checked)} />
                      </Group>
                    );
                  })}
                </Card>
              );
            })}
          </Box>
        </Stack>
      </Box>

      {dirty ? (
        <Box className={styles.saveBar}>
          <Box className={styles.saveBarInner}>
            {save.isError ? (
              <Text size="sm" c="red.7" className={styles.saveError} role="alert">{save.error.message}</Text>
            ) : (
              <Text size="sm" c="dimmed" visibleFrom="sm">
                {role === 'USER' ? `${profile ? `Perfil ${profile.label}` : 'Personalizado'} · ${permissions.length} permisos` : roleLabels[role]}
              </Text>
            )}
            <Group gap="sm" ml="auto" wrap="nowrap">
              <Button variant="default" onClick={reset} disabled={save.isPending}>Cancelar</Button>
              <Button leftSection={<IconCheck size={18} />} loading={save.isPending} onClick={() => save.mutate()}>Guardar cambios</Button>
            </Group>
          </Box>
        </Box>
      ) : null}

      {editingData ? (
        <UserFormModal user={user} onClose={() => setEditingData(false)} onCreated={() => setEditingData(false)}
          onUpdated={(updated) => {
            setEditingData(false);
            void refresh();
            notifications.show({ title: 'Cambios guardados', message: updated.name, color: 'green', icon: <IconCheck size={18} /> });
          }} />
      ) : null}

      {temporary ? <TemporaryPasswordModal result={temporary} onClose={() => setTemporary(null)} /> : null}

      <Modal opened={confirming !== null} onClose={() => { if (!action.isPending) setConfirming(null); }}
        title={confirming === 'reset' ? 'Nueva contraseña temporal' : 'Desactivar usuario'}>
        <Stack gap="md">
          <Text size="sm">
            {confirming === 'reset'
              ? `${user.name} dejará de poder entrar con su contraseña actual y se cerrará su sesión en todos sus dispositivos. Le darás una contraseña temporal nueva.`
              : `${user.name} no podrá iniciar sesión y se cerrará su sesión en todos sus dispositivos. Su historial se conserva y puedes activarlo de nuevo.`}
          </Text>
          <Group justify="flex-end">
            <Button variant="default" onClick={() => setConfirming(null)} disabled={action.isPending}>Cancelar</Button>
            <Button color={confirming === 'reset' ? undefined : 'red'} loading={action.isPending}
              onClick={() => { if (confirming) action.mutate(confirming); }}>
              {confirming === 'reset' ? 'Generar contraseña' : 'Desactivar'}
            </Button>
          </Group>
        </Stack>
      </Modal>
    </Stack>
  );
}
