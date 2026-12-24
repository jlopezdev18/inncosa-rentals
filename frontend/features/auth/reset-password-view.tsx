'use client';

import { Alert, Anchor, Button, Card, Stack, Text, Title } from '@mantine/core';
import { useForm } from '@mantine/form';
import { IconAlertCircle, IconCircleCheck } from '@tabler/icons-react';
import { useMutation } from '@tanstack/react-query';
import Link from 'next/link';
import { useSearchParams } from 'next/navigation';

import { authApi } from './api';
import { AuthLayout } from './auth-layout';
import { NewPasswordFields, validateConfirmation } from './new-password-fields';
import { validateNewPassword } from './types';

export function ResetPasswordView() {
  const token = useSearchParams().get('token') ?? '';
  const form = useForm({
    mode: 'uncontrolled',
    initialValues: { newPassword: '', confirmPassword: '' },
    validate: { newPassword: validateNewPassword, confirmPassword: validateConfirmation },
  });
  const reset = useMutation({ mutationFn: (password: string) => authApi.confirmPasswordReset(token, password) });

  return (
    <AuthLayout>
      <Card withBorder padding="xl">
        <Stack gap="md">
          <Title order={1} size="h2">Nueva contraseña</Title>
          {!token ? (
            <Alert color="red" icon={<IconAlertCircle size={18} />} role="alert">
              Este enlace está incompleto. Abre el enlace completo del correo o pide uno nuevo.
            </Alert>
          ) : reset.isSuccess ? (
            <Alert color="green" icon={<IconCircleCheck size={18} />} title="Contraseña actualizada" role="status">
              Ya puedes entrar con tu nueva contraseña. Por seguridad cerramos tu sesión en los demás dispositivos.
            </Alert>
          ) : (
            <form onSubmit={form.onSubmit((values) => { if (!reset.isPending) reset.mutate(values.newPassword); })} noValidate>
              <Stack gap="md">
                <Text c="dimmed" size="sm">Elige la contraseña con la que vas a entrar desde ahora.</Text>
                {reset.isError ? (
                  <Alert color="red" icon={<IconAlertCircle size={18} />} role="alert">{reset.error.message}</Alert>
                ) : null}
                <NewPasswordFields form={form} />
                <Button type="submit" size="md" fullWidth loading={reset.isPending}>Guardar contraseña</Button>
              </Stack>
            </form>
          )}
          {reset.isSuccess ? (
            <Button component={Link} href="/login" size="md" fullWidth>Iniciar sesión</Button>
          ) : (
            <Anchor component={Link} href="/forgot-password" size="sm">Pedir un enlace nuevo</Anchor>
          )}
        </Stack>
      </Card>
    </AuthLayout>
  );
}
