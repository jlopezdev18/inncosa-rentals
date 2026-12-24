'use client';

import { Alert, Anchor, Box, Button, Card, PasswordInput, Stack, Text, Title } from '@mantine/core';
import { useForm } from '@mantine/form';
import { notifications } from '@mantine/notifications';
import { IconAlertCircle, IconCheck, IconLock } from '@tabler/icons-react';
import { useMutation } from '@tanstack/react-query';
import { useRouter } from 'next/navigation';

import { authApi } from './api';
import { useAuth, useCurrentUser } from './auth-context';
import { AuthLayout } from './auth-layout';
import { NewPasswordFields, validateConfirmation } from './new-password-fields';
import { validateNewPassword } from './types';

export function ChangePasswordView() {
  const user = useCurrentUser();
  const { signedIn, logout } = useAuth();
  const router = useRouter();
  const forced = user.mustChangePassword;
  const form = useForm({
    mode: 'uncontrolled',
    initialValues: { currentPassword: '', newPassword: '', confirmPassword: '' },
    validate: {
      currentPassword: (value) => value ? null : forced ? 'Escribe la contraseña temporal.' : 'Escribe tu contraseña actual.',
      newPassword: (value, values) => validateNewPassword(value)
        ?? (value === values.currentPassword ? 'Debe ser distinta de la actual.' : null),
      confirmPassword: validateConfirmation,
    },
  });

  const change = useMutation({
    mutationFn: (values: { currentPassword: string; newPassword: string }) =>
      authApi.changePassword(values.currentPassword, values.newPassword),
    onSuccess: (updated) => {
      signedIn(updated);
      notifications.show({
        title: 'Contraseña actualizada',
        message: 'Cerramos tu sesión en los demás dispositivos.',
        color: 'green', icon: <IconCheck size={18} />,
      });
      router.replace('/');
    },
  });

  const content = (
    <Card withBorder padding="xl">
      <form onSubmit={form.onSubmit((values) => { if (!change.isPending) change.mutate(values); })} noValidate>
        <Stack gap="md">
          <div>
            <Title order={1} size="h2">{forced ? 'Crea tu contraseña' : 'Cambiar contraseña'}</Title>
            <Text c="dimmed" size="sm">
              {forced
                ? `Hola, ${user.name}. Entraste con una contraseña temporal: cámbiala por una que solo tú conozcas para continuar.`
                : 'Al cambiarla se cierra tu sesión en los demás dispositivos.'}
            </Text>
          </div>
          {change.isError ? (
            <Alert color="red" icon={<IconAlertCircle size={18} />} role="alert">{change.error.message}</Alert>
          ) : null}
          <PasswordInput label={forced ? 'Contraseña temporal' : 'Contraseña actual'} autoComplete="current-password"
            required autoFocus key={form.key('currentPassword')} {...form.getInputProps('currentPassword')} />
          <NewPasswordFields form={form} />
          <Button type="submit" size="md" fullWidth loading={change.isPending} leftSection={<IconLock size={18} />}>
            Guardar contraseña
          </Button>
          {forced ? (
            <Anchor component="button" type="button" size="sm" ta="center" onClick={() => void logout()}>
              Cerrar sesión
            </Anchor>
          ) : null}
        </Stack>
      </form>
    </Card>
  );

  return forced ? <AuthLayout>{content}</AuthLayout> : <Box maw={480} mx="auto">{content}</Box>;
}
