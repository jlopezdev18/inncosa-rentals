'use client';

import { Alert, Button, Group, Modal, SegmentedControl, Stack, Text, TextInput } from '@mantine/core';
import { useForm } from '@mantine/form';
import { IconAlertCircle } from '@tabler/icons-react';
import { useMutation } from '@tanstack/react-query';

import { normalizePhone, phoneValidator } from '@/components/phone-input/phone';
import { PhoneInput } from '@/components/phone-input/phone-input';
import { useCurrentUser } from '@/features/auth/auth-context';
import { canManageRole, roleDescriptions, roleLabels, type UserRole } from '@/features/auth/types';

import { usersApi } from './api';
import { defaultUserPermissions } from './permissions';
import { toRequest, type AppUser, type UserWithTemporaryPassword } from './types';

type Values = { name: string; phone: string; email: string; role: UserRole };

const roles: UserRole[] = ['USER', 'ADMIN', 'SUPERADMIN'];

type Props = {
  /** Undefined to create a user. Editing only changes the contact data; role and permissions live on the user's page. */
  user?: AppUser;
  onClose: () => void;
  onCreated: (created: UserWithTemporaryPassword) => void;
  onUpdated: (user: AppUser) => void;
};

export function UserFormModal({ user, onClose, onCreated, onUpdated }: Props) {
  const me = useCurrentUser();
  const creatableRoles = roles.filter((role) => canManageRole(me.role, role));
  const form = useForm<Values>({
    mode: 'controlled',
    initialValues: {
      name: user?.name ?? '', phone: user?.phone ?? '', email: user?.email ?? '', role: user?.role ?? 'USER',
    },
    validateInputOnBlur: true,
    validate: {
      name: (value) => !value.trim() ? 'Escribe el nombre.' : value.trim().length > 120 ? 'Admite hasta 120 caracteres.' : null,
      phone: phoneValidator('celular'),
      email: (value, values) => {
        if (!value.trim()) return values.role !== 'USER' ? 'Un administrador necesita correo para recuperar su contraseña.' : null;
        return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(value.trim()) ? null : 'Escribe un correo válido.';
      },
    },
  });

  const save = useMutation({
    mutationFn: async (values: Values) => {
      const contact = {
        name: values.name.trim(), phone: normalizePhone(values.phone) ?? values.phone.trim(), email: values.email.trim() || null,
      };
      return user
        ? { kind: 'updated' as const, user: await usersApi.update(user.id, { ...toRequest(user), ...contact }) }
        : {
          kind: 'created' as const,
          created: await usersApi.create({
            ...contact, role: values.role, permissions: values.role === 'USER' ? defaultUserPermissions : [],
          }),
        };
    },
    onSuccess: (result) => {
      if (result.kind === 'created') onCreated(result.created);
      else onUpdated(result.user);
    },
  });

  function submit(values: Values) {
    if (!save.isPending) save.mutate(values);
  }

  const needsEmail = form.values.role !== 'USER';

  return (
    <Modal opened onClose={() => { if (!save.isPending) onClose(); }} title={user ? 'Editar datos' : 'Nuevo usuario'} size="md">
      <form onSubmit={form.onSubmit(submit)} noValidate>
        <Stack gap="md">
          {save.isError ? (
            <Alert color="red" icon={<IconAlertCircle size={18} />} role="alert">{save.error.message}</Alert>
          ) : null}
          <TextInput label="Nombre" required autoComplete="off" data-autofocus key={form.key('name')} {...form.getInputProps('name')} />
          <PhoneInput label="Celular" description="Con este número inicia sesión." required autoComplete="off" key={form.key('phone')} {...form.getInputProps('phone')} />
          {!user && creatableRoles.length > 1 ? (
            <Stack gap={6}>
              <Text size="sm" fw={500}>Rol</Text>
              <SegmentedControl fullWidth value={form.values.role}
                onChange={(value) => form.setFieldValue('role', value as UserRole)}
                data={creatableRoles.map((role) => ({ value: role, label: roleLabels[role] }))} />
              <Text size="xs" c="dimmed">{roleDescriptions[form.values.role]}</Text>
            </Stack>
          ) : null}
          <TextInput label="Correo" type="email" required={needsEmail} autoComplete="off"
            description={needsEmail ? 'Aquí llega el enlace para recuperar la contraseña.' : 'Opcional.'}
            key={form.key('email')} {...form.getInputProps('email')} />
          {!user ? (
            <Text size="sm" c="dimmed">
              {form.values.role === 'USER'
                ? 'Empieza con el perfil Mostrador (clientes, rentas y calendario). Después puedes cambiar cada permiso. '
                : ''}
              Al crear el usuario verás una contraseña temporal para enviársela.
            </Text>
          ) : null}
          <Group justify="flex-end">
            <Button variant="default" onClick={onClose} disabled={save.isPending}>Cancelar</Button>
            <Button type="submit" loading={save.isPending}>{user ? 'Guardar cambios' : 'Crear usuario'}</Button>
          </Group>
        </Stack>
      </form>
    </Modal>
  );
}
